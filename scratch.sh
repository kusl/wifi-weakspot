git diff gradle/wrapper/gradle-wrapper.properties
sha256sum gradle/wrapper/gradle-wrapper.jar
# should be 621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8
./gradlew --version   # should say 9.9.4
./gradlew testDebugUnitTest assembleRelease --rerun-tasks
