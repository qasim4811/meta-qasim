# Tutorial 1: Preparation, First Build and Boot
> **Goal:** Install Yocto 6.0, build `core-image-minimal` for ARM64 and boot it in QEMU.

---

## Introduction
I rented a VPS for this (Ubuntu 24.04, 6 vCPU, 12 GB RAM, 200 GB disk). Yocto needs much more disk than Buildroot, so check it first:

```bash
df -h / && nproc && free -h
```

---

## STEP 1: Prepare the host

Install the host packages from the [Yocto system requirements](https://docs.yoctoproject.org/6.0/ref-manual/system-requirements.html), section "Ubuntu and Debian".

Create a normal user. BitBake does not run as root.

```bash
adduser qasim
usermod -aG sudo qasim
su - qasim
```

Ubuntu 24.04 blocks user namespaces, but BitBake needs them:

```bash
echo 'kernel.apparmor_restrict_unprivileged_userns=0' | sudo tee /etc/sysctl.d/60-bitbake.conf
sudo sysctl -p /etc/sysctl.d/60-bitbake.conf
```

Use `tmux`, because the first build runs for hours and it must not stop when the SSH connection is closed.

```bash
tmux new -s yocto
```

---

## STEP 2: Get Yocto

```bash
mkdir -p ~/yocto && cd ~/yocto
git clone https://git.openembedded.org/bitbake ./bitbake
./bitbake/bin/bitbake-setup init
```
Choose `poky-wrynose`, distro `poky`, machine `qemuarm64`.

Many older guides say `git clone poky`. This repository is not used any more in 6.0, `bitbake-setup` replaces it.

In **every new terminal** run this line once, otherwise you get `bitbake: command not found`:

```bash
source ~/yocto/bitbake-builds/poky-wrynose/build/init-build-env
```

---

## STEP 3: Build settings

I added this at the end of `conf/local.conf`:

```bash
DL_DIR = "/home/qasim/yocto/downloads"
SSTATE_DIR = "/home/qasim/yocto/sstate-cache"
BB_NUMBER_THREADS = "6"
PARALLEL_MAKE = "-j 6"
INHERIT += "rm_work"
EXTRA_IMAGE_FEATURES += "allow-empty-password empty-root-password allow-root-login"
```

| Line | Why |
|---|---|
| `DL_DIR`, `SSTATE_DIR` | downloads and cache are outside of the build folder, so I can use them again |
| `BB_NUMBER_THREADS`, `PARALLEL_MAKE` | 6 jobs for 6 CPU cores |
| `rm_work` | deletes the work folder of a recipe when it is finished, this saves a lot of disk |
| `EXTRA_IMAGE_FEATURES` | root login without password, only for testing |

`MACHINE` is not in this file. In 6.0 it is set by a **fragment** that `bitbake-setup` has enabled.

---

## STEP 4: Build

```bash
bitbake core-image-minimal
```
##### Output:
```bash
BUILD_SYS            = "x86_64-linux"
TARGET_SYS           = "aarch64-poky-linux"
MACHINE              = "qemuarm64"
DISTRO               = "poky"
DISTRO_VERSION       = "6.0.5"
...
NOTE: Tasks Summary: Attempted 4611 tasks of which 0 didn't need to be rerun and all succeeded.
```
It took about 7 hours. Yocto builds the compiler, glibc, the kernel and even QEMU from source. The next builds use the cache and need only minutes.

---

## STEP 5: Boot

```bash
runqemu core-image-minimal nographic slirp snapshot
```
Login is `root`.

```bash
root@qemuarm64:~# uname -a
Linux qemuarm64 6.18.59-yocto-standard #1 SMP PREEMPT Tue Oct 27 03:09:29 UTC 2026 aarch64 GNU/Linux
root@qemuarm64:~# df -h /
Filesystem                Size      Used Available Use% Mounted on
/dev/root                20.2M     13.5M      5.1M  73% /
```
The whole system uses only 13.5 MB. To leave QEMU, type `poweroff`, or press `Ctrl+A` and then `X`.

---

## Mistakes I made

| What I saw | Reason | Fix |
|---|---|---|
| `A builtin fragment 'machine/qemuarm64' is used while MACHINE has already got an assignment` | `runqemu qemuarm64` sets the machine a second time | leave out the machine name |
| `.zst images are only supported with snapshot mode` | the root filesystem is compressed | add `snapshot`. All changes in the guest are lost after poweroff |
| `Login incorrect` | root has no usable password by default | `EXTRA_IMAGE_FEATURES` from STEP 3 |

---

## Next
#### [Tutorial 2: Yocto Basics](../yocto_basics/README.md)
