// Tes concepts de gameplay. Ils ne voient que l'API du cœur (module core).
dependencies {
    implementation(project(":core"))
    implementation("org.springframework.boot:spring-boot-autoconfigure")
    implementation("org.slf4j:slf4j-api")
}
