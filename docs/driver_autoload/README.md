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

- The PCI core reads the IDs from the config space and makes a string from them, the **modalias**.
- `MODULE_DEVICE_TABLE` in the driver puts the matching string into `edu.ko`.
- Yocto runs `depmod` when it makes the image. It writes the strings of all modules into `modules.alias`.
- `udevd` gets the message from the kernel and calls `modprobe` with the modalias.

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
