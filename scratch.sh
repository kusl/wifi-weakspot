cd ~/src/kotlin/wifi-weakspot
mkdir -p app/src/main/res
for d in mdpi hdpi xhdpi xxhdpi xxxhdpi; do git mv androidApp/src/main/res/mipmap-$d app/src/main/res/; done
git rm -r -q -- . ':(exclude)docs/llm' ':(exclude)app/src/main/res' ':(exclude)gradlew' ':(exclude)gradlew.bat' ':(exclude)gradle/wrapper/gradle-wrapper.jar'
unzip -o ~/Downloads/wifi-weakspot-rewrite.zip
git add -A && git commit -m "Rewrite as com.github.kusl.wifiweakspot for Obtainium"
git push -u mine main
