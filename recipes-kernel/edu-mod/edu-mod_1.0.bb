SUMMARY = "PCIe driver for the QEMU edu device"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6"

inherit module

SRC_URI = "git://github.com/qasim4811/linux-pcie-edu-driver-arm64.git;protocol=https;branch=main \
           file://0001-add-modules_install.patch"
SRCREV = "9dc1c535c55559a02e00377e4e45b7ca674821b1"
S = "${UNPACKDIR}/${BP}/code"

MAKE_TARGETS = "module"
EXTRA_OEMAKE += "CROSS=${TARGET_PREFIX}"
