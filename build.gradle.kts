plugins {
    java
}

group = "kr.secretblueprint"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Paper 26.3 (Java 25 필요). 새 빌드가 나오면 번호만 바꿔도 됨.
    compileOnly("io.papermc.paper:paper-api:26.3.build.258-stable")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}
