# Tutorial 6: The PCIe Driver as a Recipe
> **Goal:** Build my edu driver from GitHub with Yocto, with a patch, and without changing the driver repo.

---

## Introduction
The driver is in [linux-pcie-edu-driver-arm64](https://github.com/qasim4811/linux-pcie-edu-driver-arm64). There I built it with a Makefile for Buildroot. A module must be built against **exactly** the kernel it runs in, and here this is the kernel of Yocto (6.18.59). The class `module.bbclass` does this for us.

---

## STEP 1: The missing target

`module.bbclass` runs `make modules_install` in `do_install`, but my Makefile did not have this target. I did not want to change the driver repo, so I made a patch. In a clone of the driver repo:

```bash
cd ~/linux-pcie-edu-driver-arm64/code
printf '\nmodules_install:\n\t$(MAKE) -C $(KERNEL_SRC) M=$(CURDIR) modules_install\n' >> Makefile
git diff --relative > ~/yocto/meta-qasim/recipes-kernel/edu-mod/files/0001-add-modules_install.patch
git restore Makefile
```
`--relative` makes the path `a/Makefile` and not `a/code/Makefile`. This is needed because BitBake applies the patch in the folder `S`, and this is already `code`.

---

## STEP 2: The recipe

[edu-mod_1.0.bb](/recipes-kernel/edu-mod/edu-mod_1.0.bb):

```bash
inherit module

SRC_URI = "git://github.com/qasim4811/linux-pcie-edu-driver-arm64.git;protocol=https;branch=main \
           file://0001-add-modules_install.patch"
SRCREV = "9dc1c535c55559a02e00377e4e45b7ca674821b1"
S = "${UNPACKDIR}/${BP}/code"

MAKE_TARGETS = "module"
EXTRA_OEMAKE += "CROSS=${TARGET_PREFIX}"
```

| Line | Why |
|---|---|
| `inherit module` | brings `do_compile` and `do_install` for a kernel module, and builds it against the kernel of the image |
| `SRCREV` | the exact git commit, so everybody gets the same code |
| `S = .../code` | my Makefile is in the folder `code` of the repo |
| `MAKE_TARGETS = "module"` | build only the driver here, the test program has its own recipe |
| `CROSS=${TARGET_PREFIX}` | my Makefile uses the Buildroot compiler by default, here it must use the one from Yocto |

The recipe does not say which C file is compiled. This is in my Makefile: `obj-m := edu.o`.

These are the tasks BitBake runs for it:

![BitBake tasks for the edu-mod recipe](../images/task_flow.svg)

---

## STEP 3: A mistake I made

The first build stopped here:

```bash
NOTE: Applying patch '0001-add-modules_install.patch'
ERROR: QA Issue: Missing Upstream-Status in patch
```
The patch itself was applied. But Yocto checks that every patch says if the change was sent to the original project. I added two lines at the top of the patch:

```bash
Add modules_install target, needed by module.bbclass

Upstream-Status: Pending
```

Another one: I forgot to write the real commit into `SRCREV`. Then **no** recipe could be built, also not `hello`, because BitBake reads all recipes first.

When a build fails, I look for the first line with `ERROR:` and then into `temp/log.do_<task>` of the recipe. The long Python text is mostly not needed.

---

## STEP 4: The packages

```bash
bitbake edu-mod
oe-pkgdata-util list-pkgs -p edu-mod
```
##### Output:
```bash
edu-mod
edu-mod-dbg
edu-mod-dev
edu-mod-src
kernel-module-edu-6.18.59-yocto-standard
```

- `edu.ko` is in the last one. The kernel version is in the name, because a module fits only to one kernel.
- `edu-mod` only pulls it in. So in the image I write just `edu-mod`.
- These packages are in `tmp/deploy/rpm/qemuarm64` and not in `cortexa57` like `hello`. A module fits only to the kernel it was built for, and every machine has its own kernel. `hello` runs on every board with this CPU type.

### Kernel, module and program

The two folders only sort the packages on the VPS. For the image, Yocto takes packages from both and puts them into one root filesystem:

```
qasim-image (root filesystem)
├── /usr/bin/hello
├── /usr/bin/edu_test
└── /lib/modules/6.18.59-yocto-standard/updates/edu.ko

Image (separate file)
└── the kernel itself
```

| | Where the file is | Where it runs |
|---|---|---|
| Kernel | `Image`, separate file | kernel |
| `edu.ko` | root filesystem | kernel, after it is loaded |
| `hello`, `edu_test` | root filesystem | user space |

`edu.ko` is kernel code, but it is a file in the root filesystem. The kernel starts first without it, and later `modprobe` reads the file and loads it. So both must have the same version. Yocto takes care of this, because it builds the kernel and the module together.

---

## Next
#### [Tutorial 7: How the Driver is loaded at Boot](../driver_autoload/README.md)
