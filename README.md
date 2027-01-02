# meta-qasim: My Yocto Layer with a PCIe Driver (Qasim)

# From an Empty Layer to my own Driver in my own Image
> **Learning project** | Yocto 6.0 (Wrynose) | Linux 6.18 | QEMU ARM64 | BitBake

This repository is my own Yocto layer. It builds a small Linux image for ARM64 with my PCIe driver, a test program for it, and a small hello program.

I wrote the driver before in another repo: [linux-pcie-edu-driver-arm64](https://github.com/qasim4811/linux-pcie-edu-driver-arm64). There I used Buildroot, and I copied the driver into the guest by hand. Here I wanted to do it the way it is done in a real product: the driver is a package, the package is in the image, and it loads by itself at boot.

All outputs shown here are from my own runs.

![From source code to the running image](./docs/images/overview.svg)

- The driver code stays in its own repo. This layer has only the **recipes**, one patch and `hello.c`.
- Every recipe makes one or more **packages** (`.rpm`).
- The **image recipe** says which packages go into the root filesystem.

## Status

| Part | State |
|---|---|
| `hello`, my first recipe | works |
| `edu-mod`, the PCIe driver | works, loaded by udev at boot |
| `edu-test`, the test program | works, factorial and MSI are OK |
| `qasim-image`, my own image | works |
| DMA | not yet, it needs an SMMU (see [Tutorial 7](./docs/driver_autoload/README.md)) |

## What is in this layer

```
meta-qasim/
├── conf/layer.conf                      makes this folder a layer
├── recipes-apps/
│   ├── hello/hello_1.0.bb               small C program
│   └── edu-test/edu-test_1.0.bb         test program for the driver
├── recipes-kernel/
│   └── edu-mod/
│       ├── edu-mod_1.0.bb               the PCIe driver
│       └── files/0001-add-modules_install.patch
└── recipes-core/
    └── images/qasim-image.bb            my image
```

BitBake finds the recipes with the pattern `recipes-*/*/*.bb` from `layer.conf`. So there must be exactly two folders and then the recipe file.

## What I learned / what this layer covers

- BitBake, recipes, classes, layers, and the difference between machine, distro and image
- The tasks from `do_fetch` to the package, and the folders `S`, `B` and `D`
- Out-of-tree kernel module with `inherit module`
- Carrying a patch in my own layer, without changing the original repo
- Package splitting, `DEPENDS` and `RDEPENDS`
- sstate: why the first build takes hours and the next one minutes
- How udev, modalias and `depmod` work together

## NOTE
- This is a learning project on an emulated machine.
- It is for Yocto 6.0 (Wrynose). Many guides on the internet are for older versions, and some lines are different there, for example `S = "${WORKDIR}/git"`.
- Root login without a password is only for testing.

## Quick start

You need about 100 GB of free disk. My build machine is an Ubuntu 24.04 VPS with 6 vCPU and 12 GB RAM. Prepare the host first, see [Tutorial 1](./docs/preparation/README.md), STEP 1.

**1. Get Yocto 6.0**

```bash
mkdir -p ~/yocto && cd ~/yocto
git clone https://git.openembedded.org/bitbake ./bitbake
./bitbake/bin/bitbake-setup init
```
Choose `poky-wrynose`, then the distro `poky` and the machine `qemuarm64`. I kept `poky-wrynose` as the folder name.

**2. Get this layer and add it**

```bash
git clone https://github.com/qasim4811/meta-qasim.git ~/yocto/meta-qasim
source ~/yocto/bitbake-builds/poky-wrynose/build/init-build-env
bitbake-layers add-layer ~/yocto/meta-qasim
bitbake-layers show-layers
```

**3. Allow root login without a password (only for testing)**

```bash
echo 'EXTRA_IMAGE_FEATURES += "allow-empty-password empty-root-password allow-root-login"' >> conf/local.conf
```

**4. Build and boot**

```bash
bitbake qasim-image
runqemu qasim-image nographic slirp snapshot qemuparams="-device edu"
```

The first build takes long, because Yocto also builds the compiler, glibc and the kernel. On my VPS it was about 7 hours. After that the results come from the sstate cache, and a change in my own recipe takes only minutes.

**5. Test in the guest (login `root`)**

```bash
edu_test
```

##### Output:

```bash
 0! = 1
 1! = 1
 ...
12! = 479001600
test IRQ: count 13 -> 14 (OK)
DMA to edu: Operation not supported
```

13 factorials gave 13 interrupts, and the test IRQ makes it 14. So ioctl, MMIO and MSI work.

## Tutorials

### [Tutorial 1: Preparation, First Build and Boot](./docs/preparation/README.md)
Setting up the host, `bitbake-setup`, the build settings, the first build of `core-image-minimal` and booting it in QEMU.

### [Tutorial 2: Yocto Basics, Layers, Recipes and Tasks](./docs/yocto_basics/README.md)
The important words, machine vs distro vs image, the tasks of one recipe, sstate and variables, checked with real files.

### [Tutorial 3: Create the Layer meta-qasim](./docs/create_layer/README.md)
`bitbake-layers create-layer`, `layer.conf` line by line, and adding the layer to the build.

### [Tutorial 4: The First Recipe, hello](./docs/hello_recipe/README.md)
A small C program, where BitBake looks for local files, `do_compile`, `do_install` and the packages.

### [Tutorial 5: My own Image, qasim-image](./docs/own_image/README.md)
Why the image recipe is better than `local.conf`, `packagegroup-core-boot`, and built vs installed vs loaded.

### [Tutorial 6: The PCIe Driver as a Recipe](./docs/driver_recipe/README.md)
Building my driver from GitHub with `inherit module`, a patch for the Makefile, and the mistakes I made.

### [Tutorial 7: How the Driver is loaded at Boot](./docs/driver_autoload/README.md)
Modalias, `MODULE_DEVICE_TABLE`, `depmod` and udev, and why DMA does not work yet.

### [Tutorial 8: The Test Program, edu-test](./docs/test_app/README.md)
The recipe for the test program, `RDEPENDS`, and the results.

## Next steps

- [ ] Kernel config fragment and a kernel patch (`linux-yocto_%.bbappend`)
- [ ] SMMUv3 in QEMU, so that DMA works
- [ ] Own distro config with systemd
- [ ] SDK, kas file, licences and SBOM
- [ ] Raspberry Pi as real hardware

## Software Requirements
* **Host:** Ubuntu 24.04 (VPS), x86-64
* **Yocto:** 6.0.5 Wrynose (LTS), BitBake 2.18
* **Target:** QEMU `qemuarm64` (Cortex-A57), Linux 6.18.59-yocto-standard

## References
* [Yocto Project Overview and Concepts Manual](https://docs.yoctoproject.org/6.0/overview-manual/index.html)
* [Yocto Project Development Tasks Manual](https://docs.yoctoproject.org/6.0/dev-manual/index.html)
* [BitBake User Manual](https://docs.yoctoproject.org/bitbake/2.18/index.html)
* [Bootlin Yocto training slides](https://bootlin.com/doc/training/yocto/yocto-slides.pdf)
* QEMU [edu device specification](https://www.qemu.org/docs/master/specs/edu.html)
