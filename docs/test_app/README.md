# Tutorial 8: The Test Program, edu-test
> **Goal:** Write the recipe for the test program and run it against the driver.

---

## Introduction
`edu_test.c` is in the same repo as the driver. But it is a normal C program and not a kernel module, so `inherit module` does not fit. I wrote the two tasks myself, like for `hello`.

---

## STEP 1: The recipe

[edu-test_1.0.bb](/recipes-apps/edu-test/edu-test_1.0.bb):

```bash
SRC_URI = "git://github.com/qasim4811/linux-pcie-edu-driver-arm64.git;protocol=https;branch=main"
SRCREV = "9dc1c535c55559a02e00377e4e45b7ca674821b1"
S = "${UNPACKDIR}/${BP}/code"

do_compile() {
    ${CC} ${CFLAGS} ${LDFLAGS} edu_test.c -o edu_test
}

do_install() {
    install -d ${D}${bindir}
    install -m 0755 edu_test ${D}${bindir}
}

RDEPENDS:${PN} = "edu-mod"
```

- The repo is downloaded only once. Both recipes take it from `~/yocto/downloads`, but each one gets its own copy to work with.
- The patch is not needed here, because I don't use the Makefile.
- `RDEPENDS` means: who installs `edu-test` also gets the driver. `DEPENDS` would be for things that are needed to **build**.

---

## STEP 2: Build and check

```bash
bitbake edu-test
oe-pkgdata-util list-pkg-files edu-test
oe-pkgdata-util read-value RDEPENDS edu-test
```
##### Output:
```bash
edu-test:
        /usr/bin/edu_test
edu-mod glibc (>= 2.43+git0+c35a0335ca)
```
I wrote only `edu-mod`. Yocto looked into the program and added `glibc` itself.

---

## STEP 3: Run it

The image now has everything:

```bash
IMAGE_INSTALL = "packagegroup-core-boot hello edu-mod edu-test"
```

```bash
bitbake qasim-image
runqemu qasim-image nographic slirp snapshot qemuparams="-device edu"
```
##### Output of `edu_test`:
```bash
 0! = 1
 1! = 1
 2! = 2
 3! = 6
 4! = 24
 5! = 120
 6! = 720
 7! = 5040
 8! = 40320
 9! = 362880
10! = 3628800
11! = 39916800
12! = 479001600
test IRQ: count 13 -> 14 (OK)
DMA to edu: Operation not supported
```

13 factorials gave 13 interrupts, and the test IRQ makes it 14. So ioctl, MMIO and MSI work. DMA is refused because there is no SMMU yet, see Tutorial 7.

---

## Next
Kernel config and kernel patch with `linux-yocto_%.bbappend`, and SMMUv3. This is work in progress.
