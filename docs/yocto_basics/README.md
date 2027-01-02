# Tutorial 2: Yocto Basics, Layers, Recipes and Tasks
> **Goal:** Understand the words that are used everywhere in Yocto, with the real files of my build.

---

## Introduction
In the beginning the names were confusing for me. These are the ones I needed first:

| Word | Meaning | Example |
|---|---|---|
| BitBake | the tool that reads recipes and runs the tasks | `bitbake busybox` |
| Recipe (`.bb`) | how to build one software | `busybox_1.37.0.bb` |
| Class (`.bbclass`) | steps that many recipes share | `module.bbclass` |
| Package | the result of a recipe | `busybox-...rpm` |
| Image | the root filesystem, made from many packages. The kernel is a separate file | `core-image-minimal` |
| Layer | folder with recipes, classes and config | `meta-poky`, `meta-qasim` |

---

## STEP 1: Layers

`conf/bblayers.conf` has the list of layers. With my layer there are four:

![The four layers in this build](../images/layers.svg)

- `meta-poky` is the **layer**, `poky` is the **distro** inside it (`conf/distro/poky.conf`).
- If two layers have the same recipe, the one with the higher priority is used.

---

## STEP 2: Machine, distro and image

| | Question | Example |
|---|---|---|
| **MACHINE** | Which hardware? | `qemuarm64`: CPU type, kernel, serial console |
| **DISTRO** | Which rules for the whole system? | `poky`: init system, features, package format |
| **Image** | Which packages are installed? | `qasim-image` |

They are separate, so I can change the board without touching my recipes.

### image and Image

This confused me, because the same word is used for two things:

| Name | What it is | Made by |
|---|---|---|
| image, for example `qasim-image` | the **root filesystem** | the image recipe |
| `Image` (the file) | the ARM64 **kernel** | the recipe `linux-yocto` |

An image recipe does not make a package. It takes the finished packages and puts them into a root filesystem. The image needs the kernel to boot, so BitBake builds both and puts them into the same folder:

```bash
tmp/deploy/images/qemuarm64/
  Image                                    # kernel
  qasim-image-qemuarm64.rootfs.ext4.zst    # root filesystem
```

`runqemu` takes both files from there. There is no dtb file, because QEMU makes the device tree itself. On a real board the dtb and the bootloader are also needed, and `wic` can put everything into one file for the SD card.

---

## STEP 3: The tasks of one recipe

Every recipe goes through the same tasks. I checked it with busybox:

```bash
bitbake -c cleansstate busybox
bitbake busybox
cat tmp/work/cortexa57-poky-linux/busybox/1.37.0/temp/log.task_order
```
##### Output (shortened):
```bash
do_fetch
do_prepare_recipe_sysroot
do_unpack
do_patch
do_configure
do_compile
do_install
do_populate_sysroot
do_package
do_package_qa
do_package_write_rpm
do_rm_work
```

Three folders are important, and recipes use them as variables:

| Variable | Meaning |
|---|---|
| `S` | source code |
| `B` | where it is compiled |
| `D` | where the finished files are copied. It looks like the root filesystem of the target |

`do_compile` makes the program. `do_install` only copies it into `D`, it does not install anything on the target.

These variables exist only inside BitBake. `echo $D` in the terminal shows nothing. To see a value:

```bash
bitbake-getvar -r busybox D
```

---

## STEP 4: sstate, why the second build is fast

For every task BitBake calculates a signature from its inputs (recipe lines, variables, patches). If the signature is the same as before, it takes the result from `sstate-cache` and does not run the task again.

- Change only `SUMMARY`: it packages again, but does not compile.
- Change `CFLAGS`: it compiles again.
- Change something that all recipes use: nearly everything is built again.

---

## STEP 5: Variables

| Operator | Meaning |
|---|---|
| `=` | set |
| `?=` | set only if it has no value yet |
| `+=` | add now, **with** a space |
| `:append` | add at the very end, **without** a space |

```bash
A = "one"
A:append = " two"
A += "three"
```
The result is `one three two`, because `:append` always waits until the end.

---

## Next
#### [Tutorial 3: Create the Layer](../create_layer/README.md)
