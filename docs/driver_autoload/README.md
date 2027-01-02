# Tutorial 7: How the Driver is loaded at Boot
> **Goal:** Boot the image with the edu device and understand why the driver is loaded without `insmod`.

---

## STEP 1: Boot with the device

Add `edu-mod` to `IMAGE_INSTALL` in `qasim-image.bb`, then:

```bash
bitbake qasim-image
runqemu qasim-image nographic slirp snapshot qemuparams="-device edu"
```
In the guest:
```bash
dmesg
```
##### Output (only the edu lines):
```bash
[    2.535593] pci 0000:00:05.0: [1234:11e8] type 00 class 0x00ff00 conventional PCI endpoint
[    2.537211] pci 0000:00:05.0: BAR 0 [mem 0x00000000-0x000fffff]
[    5.285518] udevd[117]: starting eudev-3.2.14
[    5.732337] edu: loading out-of-tree module taints kernel.
[    5.796505] edu 0000:00:05.0: enabling device (0000 -> 0002)
[    5.798771] edu 0000:00:05.0: edu v1.0, liveness 0xedcba987
[    5.803356] edu 0000:00:05.0: IRQ 39 (MSI)
[    5.803513] edu 0000:00:05.0: 28-bit DMA not possible here (no IOMMU?), DMA disabled
```

| Line | Meaning |
|---|---|
| `[1234:11e8]` | the PCI core found the edu device |
| `BAR 0 [mem 0x00000000-0x000fffff]` | only the size: a 1 MB address range. The real address is assigned later |
| `taints kernel` | normal for a module that is not part of the kernel source |
| `liveness 0xedcba987` | BAR0 works (`~0x12345678`) |
| `IRQ 39 (MSI)` | the MSI interrupt is ready |

The driver was loaded at 5.7 s, before I logged in. I did not call `modprobe`.

---

## STEP 2: Who loads it

![How udev loads the driver at boot](../images/driver_autoload.svg)

There are two sides, the device and the driver. Both have the IDs `1234:11e8`, and both make a string from them. They do not know each other, only the strings are compared.

### Side 1: the device, at boot

The PCI core scans the bus and reads the IDs from the config space of every device:

| Offset | Register | edu |
|---|---|---|
| `0x00` | Vendor ID | `0x1234` |
| `0x02` | Device ID | `0x11e8` |

It saves them in `struct pci_dev` and makes the **modalias** from them:

```bash
pci:v00001234d000011E8sv...
```
`v` is the vendor and `d` is the device. After that come subsystem IDs and class.

### Side 2: the driver, at build time

In the driver I say which devices it supports:

```c
static const struct pci_device_id edu_ids[] = {
	{ PCI_DEVICE(0x1234, 0x11e8) },
	{ }
};
MODULE_DEVICE_TABLE(pci, edu_ids);
```

1. When the module is compiled, the kernel build makes a string from this table and puts it into `edu.ko`.
2. Yocto runs `depmod` when it makes the root filesystem. `depmod` opens every `.ko` file in `/lib/modules/6.18.59-yocto-standard/`, reads the strings, and writes them into one file, `modules.alias`:

```bash
alias pci:v00001234d000011E8sv*sd*bc*sc*i* edu
```
`*` means any value. In words: for a device with this string, load the module `edu`.

`depmod` does **not** look for devices and it does not ask the PCI core. It runs on the VPS, where no edu device exists. It only reads the `.ko` files.

### Both sides together, step by step

Steps 1 and 2 happen on the VPS when the image is built, all others at boot. The times are from my log above.

| Step | Time | Who | What |
|---|---|---|---|
| 1 | build | compiler | makes `edu.ko` with the string `pci:v00001234d000011E8...` inside |
| 2 | build | `depmod` | reads `edu.ko` and writes the string into `modules.alias` |
| 3 | 2.5 s | PCI core | finds the device `1234:11e8`, there is no driver for it yet |
| 4 | 5.3 s | `udevd` | starts and gets the message about this device |
| 5 | | `udevd` | calls `modprobe` with the modalias |
| 6 | | `modprobe` | searches in `modules.alias` and finds `edu` |
| 7 | 5.7 s | `modprobe` | loads `edu.ko` into the kernel |
| 8 | | driver | registers itself: "I support `1234:11e8`, my function is `edu_probe`" |
| 9 | | PCI core | compares this with the device from step 3 and calls `edu_probe()` |
| 10 | 5.8 s | `edu_probe()` | prints `edu v1.0, liveness 0xedcba987` |

The message about the device comes first at 2.5 s, but udev is not running at this time. When udev starts, the kernel is asked to send the messages for all devices again, so nothing is lost.

### Why does the driver register, if modprobe already found it?

This was my question too. `modprobe` tells the kernel only "load this file". It does not say for which device. For the kernel it is just a module, it could also be a filesystem.

So the driver must tell the PCI core two things, and this is what `module_pci_driver(edu_driver)` does:

```c
static struct pci_driver edu_driver = {
	.name     = "edu",
	.id_table = edu_ids,      /* which devices I support */
	.probe    = edu_probe,    /* which function to call  */
	.remove   = edu_remove,
};
```

Before this, the PCI core knows the device but not the function `edu_probe`. So the IDs are compared two times:

- Step 6, with the string: which **file** must be loaded?
- Step 9, with the ID table: which **device** belongs to this driver?

With `insmod edu.ko` by hand, steps 4 to 7 are not needed, but steps 8 to 10 are the same. udev only does the work of typing `insmod`.

You can compare both sides in the guest:

```bash
cat /sys/bus/pci/devices/0000:00:05.0/modalias
grep edu /lib/modules/*/modules.alias
```

Without `-device edu` the file `edu.ko` is still in the image, but it is not loaded. There is no device, so there is no modalias.

---

## STEP 3: Why DMA does not work yet

edu can address only 28 bits, so up to `0x0FFFFFFF`. RAM on QEMU virt starts at `0x40000000`. Without an SMMU the device can not reach any RAM, and the driver switches DMA off.

With SMMUv3 it works. I did this already with Buildroot, see [Tutorial 8 of the driver repo](https://github.com/qasim4811/linux-pcie-edu-driver-arm64/blob/main/docs/dma/README.md). In this layer it is one of the next steps.

---

## Next
#### [Tutorial 8: The Test Program](../test_app/README.md)
