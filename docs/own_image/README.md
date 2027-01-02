# Tutorial 5: My own Image, qasim-image
> **Goal:** Put the hello package into an own image and run it in QEMU.

---

## Introduction
After `bitbake hello` the package exists, but it is **not** in the image. For a quick test I can add it in `local.conf`:

```bash
IMAGE_INSTALL:append = " hello"
```
But `local.conf` is only on my computer. Who clones this layer does not get it. So the right place is an image recipe in the layer.

---

## STEP 1: The image recipe

[qasim-image.bb](/recipes-core/images/qasim-image.bb), first version:

```bash
SUMMARY = "Qasim's image"
LICENSE = "MIT"

inherit core-image

IMAGE_INSTALL = "packagegroup-core-boot hello"
```

There is no `SRC_URI` and no `do_compile`, because an image only collects packages.

`packagegroup-core-boot` is one name for the packages that are needed to boot: busybox, init and the base files. glibc is also not in my list. It comes automatically, because `hello` needs it at runtime.

---

## STEP 2: Build and run

```bash
bitbake qasim-image
runqemu qasim-image nographic slirp snapshot
```
In the guest (login `root`):
```bash
hello
```
The kernel and busybox are not built again. They are the same as in `core-image-minimal`, so BitBake takes them from before. Only the new root filesystem is made.

---

## Built, installed, loaded

These three words are different, and I mixed them up at first:

| Word | Meaning |
|---|---|
| built | the `.rpm` is on the VPS |
| installed | the file is in the image |
| loaded | only for a kernel module: it runs in the kernel (`lsmod`) |

---

## Next
#### [Tutorial 6: The PCIe Driver as a Recipe](../driver_recipe/README.md)
