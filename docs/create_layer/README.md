# Tutorial 3: Create the Layer meta-qasim
> **Goal:** Make an own layer, add it to the build and check that BitBake finds a recipe in it.

---

## STEP 1: Create it

`bitbake-layers` does not write into a folder that already exists. I had already the git repo, so I created the layer in `/tmp` and copied it:

```bash
bitbake-layers create-layer /tmp/meta-qasim
cp -r /tmp/meta-qasim/. ~/yocto/meta-qasim/
```

---

## STEP 2: layer.conf

[conf/layer.conf](/conf/layer.conf) makes this folder a layer:

```bash
BBPATH .= ":${LAYERDIR}"

BBFILES += "${LAYERDIR}/recipes-*/*/*.bb \
            ${LAYERDIR}/recipes-*/*/*.bbappend"

BBFILE_COLLECTIONS += "meta-qasim"
BBFILE_PATTERN_meta-qasim = "^${LAYERDIR}/"
BBFILE_PRIORITY_meta-qasim = "6"

LAYERDEPENDS_meta-qasim = "core"
LAYERSERIES_COMPAT_meta-qasim = "wrynose"
```

| Line | Why |
|---|---|
| `LAYERDIR` | the path of this layer, BitBake fills it in |
| `BBFILES` | where the recipes are. Exactly two folders, then the file |
| `BBFILE_PRIORITY` | 6 is higher than 5 of the other layers |
| `LAYERDEPENDS` | this layer needs the layer `core`, this is OpenEmbedded-Core |
| `LAYERSERIES_COMPAT` | works with Yocto 6.0 (wrynose) |

`core` is the name of OpenEmbedded-Core, the folder is `openembedded-core/meta`. The name comes from `BBFILE_COLLECTIONS` in its own `layer.conf`, it is not the folder name. My recipes need it, for example for `inherit module`, `inherit core-image` and `packagegroup-core-boot`. The line is only a check: if the layer is missing, BitBake stops with an error. It does not add the layer.

The folder depth is important:

```bash
recipes-kernel/edu-mod/edu-mod_1.0.bb     # found
recipes-kernel/edu-mod_1.0.bb             # not found: Nothing PROVIDES 'edu-mod'
```

---

## STEP 3: Add it to the build

```bash
bitbake-layers add-layer ~/yocto/meta-qasim
bitbake-layers show-layers
```
This adds one line to `conf/bblayers.conf`.

---

## STEP 4: Test it

`create-layer` also makes an example recipe. It only prints a text:

```bash
bitbake example
```
##### Output:
```bash
***********************************************
*                                             *
*  Example recipe created by bitbake-layers   *
*                                             *
***********************************************
NOTE: Tasks Summary: Attempted 1310 tasks of which 1288 didn't need to be rerun and all succeeded.
```
Only 22 tasks were new (1310 - 1288). The layer works.

---

## Next
#### [Tutorial 4: The First Recipe, hello](../hello_recipe/README.md)
