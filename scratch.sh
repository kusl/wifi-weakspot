cd ~/src/kotlin/wifi-weakspot
SUM=b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b
./gradlew wrapper --gradle-version=9.9.4 --gradle-distribution-sha256-sum=$SUM \
  && ./gradlew wrapper --gradle-version=9.9.4 --gradle-distribution-sha256-sum=$SUM
  