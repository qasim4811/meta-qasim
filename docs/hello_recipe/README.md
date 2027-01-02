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

I wanted to look into the work folder, but there was only `temp`. The reason is `rm_work`. To keep the folders of my own recipes I added this to `local.conf`:

```bash
RM_WORK_EXCLUDE += "hello edu-mod edu-test"
```

---

## Next
#### [Tutorial 5: My own Image](../own_image/README.md)
