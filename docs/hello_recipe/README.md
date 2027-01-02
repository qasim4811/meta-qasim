# Tutorial 4: The First Recipe, hello
> **Goal:** Write a recipe for a small C program and find the result in the package.

---

## STEP 1: The files

```
recipes-apps/hello/
├── hello_1.0.bb
└── files/
    └── hello.c
```
BitBake looks for local files only in **subfolders** next to the recipe: `hello-1.0/`, `hello/` or `files/`. If `hello.c` is directly beside the recipe, it is not found.

---

## STEP 2: The recipe

[hello_1.0.bb](/recipes-apps/hello/hello_1.0.bb):

```bash
SRC_URI = "file://hello.c"
S = "${UNPACKDIR}"

do_compile() {
    ${CC} ${CFLAGS} ${LDFLAGS} hello.c -o hello
}

do_install() {
    install -d ${D}${bindir}
    install -m 0755 hello ${D}${bindir}
}
```

| Part | Why |
|---|---|
| `file://` | take the file from this layer. It is not a Linux command, just an address like `https://` |
| `S = "${UNPACKDIR}"` | a single file is copied directly into this folder |
| `${CC}` | the ARM64 cross compiler, not the `gcc` of the VPS |
| `${D}${bindir}` | `/usr/bin` inside the folder `D`. Without `${D}` it would try to write into `/usr/bin` of the VPS |

The name comes from the file name: `hello_1.0.bb` gives `PN = hello` and `PV = 1.0`.

### The complete paths

Every recipe has its own work folder. For `hello` it is:

```bash
~/yocto/bitbake-builds/poky-wrynose/build/tmp/work/cortexa57-poky-linux/hello/1.0/
```

This path is `WORKDIR`. `UNPACKDIR` and `D` are two folders inside it:

| In the recipe | Path inside `WORKDIR` | What is there |
|---|---|---|
| `${UNPACKDIR}` | `sources/` | `hello.c`, and after `do_compile` also the program `hello` |
| `${D}` | `image/` | the finished files, sorted like on the target |
| `${bindir}` | `/usr/bin` | only a name for this path |
| `${D}${bindir}` | `image/usr/bin/` | the program `hello`, copied by `do_install` |

So this line in the recipe:

```bash
install -m 0755 hello ${D}${bindir}
```
does this:

```bash
sources/hello   ->   image/usr/bin/hello
```
On the target the part `image` is gone and the file is `/usr/bin/hello`.

`UNPACKDIR`, `D` and `bindir` are defined by OpenEmbedded-Core, I only use them. To see the real path:

```bash
bitbake-getvar -r hello UNPACKDIR
bitbake-getvar -r hello D
```

---

## STEP 3: Build and check

```bash
bitbake hello
oe-pkgdata-util list-pkg-files hello
ls -lh tmp/deploy/rpm/cortexa57 | grep hello
```
##### Output:
```bash
hello:
        /usr/bin/hello

8.3K  hello-1.0-r0.cortexa57.rpm
 11K  hello-dbg-1.0-r0.cortexa57.rpm
5.8K  hello-dev-1.0-r0.cortexa57.rpm
6.6K  hello-src-1.0-r0.cortexa57.rpm
```
One recipe gives several packages. Only the first one goes into the image, the others are for debugging and development.

### Where is hello now

`/usr/bin/hello` in the output is the path **on the target**, not on the VPS. On the VPS this file does not exist. This was confusing for me, because both machines have a `/usr/bin`.

| Step | Where is `hello` |
|---|---|
| `do_compile` | VPS, work folder: `sources/hello` |
| `do_install` | VPS, work folder: `image/usr/bin/hello` |
| `do_package_write_rpm` | VPS, inside `tmp/deploy/rpm/cortexa57/hello-1.0-r0.cortexa57.rpm` |
| `bitbake qasim-image` | VPS, inside the root filesystem `tmp/deploy/images/qemuarm64/qasim-image-qemuarm64.rootfs.ext4.zst` |
| after boot | target: `/usr/bin/hello` |

The `.rpm` file is not on the target, only its content. To look into the package on the VPS:

```bash
sudo apt install -y rpm2cpio cpio
rpm2cpio tmp/deploy/rpm/cortexa57/hello-1.0-r0.cortexa57.rpm | cpio -t
```

### The work folder is empty

I wanted to look into the work folder, but there was only `temp`. The reason is `rm_work`. To keep the folders of my own recipes I added this to `local.conf`:

```bash
RM_WORK_EXCLUDE += "hello edu-mod edu-test"
```

Then build it again from the start. Without `cleansstate` BitBake takes the finished package from the cache, and the folders are not created:

```bash
bitbake -c cleansstate hello
bitbake hello
```

---

## Next
#### [Tutorial 5: My own Image](../own_image/README.md)
