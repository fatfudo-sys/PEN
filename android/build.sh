#!/usr/bin/env bash
# 建立並簽署 App：同時產生直接安裝用的 .apk 和上架 Google Play 用的 .aab。
# 不需要 Android Studio 或 Gradle，只要 JDK（17 或 21）、Maven、python3、curl、unzip。
# 第一次會從 Google 下載 Android 16 平台和 build-tools（約 130 MB，使用即表示同意 Android SDK 授權條款）。
# 用法：android/build.sh <金鑰檔.jks> <金鑰密碼檔> [輸出資料夾]
# 金鑰不在版本庫裡；沒有原來的金鑰就無法更新已發布的 App。
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd); root=$(dirname "$here")
ks=${1:?請指定金鑰檔}; pw=${2:?請指定金鑰密碼檔}; out=${3:-$here/build/out}
code=3; name=1.1.1; min=29; target=36
b=$here/build; w=$b/work; sdk=${LANTING_SDK:-$b/sdk}; rm -rf "$w"; mkdir -p "$w/cls" "$w/gen" "$w/assets" "$w/dex" "$w/base" "$sdk" "$out"

get() { # 檔名 sha1 解壓到
  [ -d "$sdk/$3" ] && return
  curl -fL -o "$sdk/$1" "https://dl.google.com/android/repository/$1"; echo "$2  $sdk/$1" | sha1sum -c --quiet
  unzip -qo "$sdk/$1" -d "$sdk/$3.tmp"; mv "$sdk/$3.tmp"/* "$sdk/$3"; rmdir "$sdk/$3.tmp"; rm "$sdk/$1"
}
get platform-36_r02.zip 2c1a80dd4d9f7d0e6dd336ec603d9b5c55a6f576 platform
get build-tools_r36_linux.zip b0b6376977657e8ad9b969bacf4093601da2c6fb tools
[ -d "$sdk/bundletool" ] || mvn -q -B -f "$here/pom.xml" dependency:copy-dependencies -DoutputDirectory="$sdk/bundletool"
jar=$sdk/platform/android.jar; t=$sdk/tools

python3 "$here/brand.py" "$root/index.html" "$here/logo.svg" "$w/assets/index.html"
"$t/aapt2" compile --dir "$here/res" -o "$w/res.zip"
link=("$t/aapt2" link -I "$jar" --manifest "$here/AndroidManifest.xml" --min-sdk-version $min --target-sdk-version $target --version-code $code --version-name $name -A "$w/assets")
"${link[@]}" --java "$w/gen" -o "$w/raw.apk" "$w/res.zip"
"${link[@]}" --proto-format -o "$w/base.apk" "$w/res.zip"
find "$here/src" "$w/gen" -name '*.java' > "$w/src.txt"
javac -nowarn -Xlint:-options -encoding UTF-8 --release 8 -cp "$jar" -d "$w/cls" @"$w/src.txt"
"$t/d8" --release --min-api $min --lib "$jar" --output "$w/dex" $(find "$w/cls" -name '*.class')

# .apk
(cd "$w/dex" && zip -q -X "$w/raw.apk" classes.dex)
"$t/zipalign" -f -p 4 "$w/raw.apk" "$w/al.apk"
"$t/apksigner" sign --ks "$ks" --ks-pass "file:$pw" --v3-signing-enabled true --out "$out/lanting-$name.apk" "$w/al.apk"; rm -f "$out/lanting-$name.apk.idsig"
"$t/apksigner" verify --min-sdk-version $min "$out/lanting-$name.apk"

# .aab
unzip -q "$w/base.apk" -d "$w/base"; mkdir -p "$w/base/manifest" "$w/base/dex"
mv "$w/base/AndroidManifest.xml" "$w/base/manifest/"; cp "$w/dex/classes.dex" "$w/base/dex/"
(cd "$w/base" && zip -q -r -X "$w/base.zip" .)
bt=(java -cp "$sdk/bundletool/*" com.android.tools.build.bundletool.BundleToolMain)
"${bt[@]}" build-bundle --modules="$w/base.zip" --output="$w/app.aab"
"${bt[@]}" validate --bundle="$w/app.aab" > /dev/null
alias=$(keytool -list -keystore "$ks" -storepass:file "$pw" 2>/dev/null | grep PrivateKeyEntry | cut -d, -f1)
jarsigner -keystore "$ks" -storepass:file "$pw" -signedjar "$out/lanting-$name.aab" "$w/app.aab" "$alias" > /dev/null
jarsigner -verify "$out/lanting-$name.aab" | grep -m1 'verified'
ls -l "$out"
