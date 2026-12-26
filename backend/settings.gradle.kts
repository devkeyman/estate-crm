plugins {
    // JDK 21 toolchain을 로컬에 없을 때 자동으로 내려받는다(로컬 개발 PC는 JDK 17만 있어도 된다).
    // Docker 빌드(gradle:8-jdk21)에서는 이미 JDK 21이 있어 다운로드하지 않는다.
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

rootProject.name = "crm-ledger"
