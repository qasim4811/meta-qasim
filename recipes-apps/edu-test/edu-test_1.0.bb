SUMMARY = "PCIe driver for the QEMU edu device test"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/GPL-2.0-only;md5=801f80980d171dd6425610833a22dbe6"



SRC_URI = "git://github.com/qasim4811/linux-pcie-edu-driver-arm64.git;protocol=https;branch=main "
SRCREV = "9dc1c535c55559a02e00377e4e45b7ca674821b1"
S = "${UNPACKDIR}/${BP}/code"

do_compile() {
    ${CC} ${CFLAGS} ${LDFLAGS} edu_test.c -o edu_test
}

do_install() {
    install -d ${D}${bindir}
    install -m 0755 edu_test  ${D}${bindir}
}

RDEPENDS:${PN} = "edu-mod"

