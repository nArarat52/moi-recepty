param([switch]$Install)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path -Parent $PSScriptRoot
$javaCandidates=@(
    "$env:ProgramFiles\Android\Android Studio1\jbr",
    "$env:ProgramFiles\Android\Android Studio\jbr",
    $env:JAVA_HOME
)
$jdk=$javaCandidates | Where-Object { $_ -and (Test-Path -LiteralPath (Join-Path $_ 'lib\jvm.cfg')) } | Select-Object -First 1
if(-not $jdk){throw 'Установите Android Studio с JDK 17+ или укажите JAVA_HOME.'}
$env:JAVA_HOME=$jdk
if(-not $env:ANDROID_HOME){$env:ANDROID_HOME=Join-Path $env:LOCALAPPDATA 'Android\Sdk'}
Push-Location (Join-Path $projectRoot 'android')
try {
    & .\gradlew.bat "-Dorg.gradle.java.home=$jdk" assembleDebug --console=plain
    if($LASTEXITCODE -ne 0){throw 'Сборка Android завершилась ошибкой.'}
    $outputPath='app\build\outputs\apk\debug'
    $metadata=Get-Content -Raw -LiteralPath (Join-Path $outputPath 'output-metadata.json') | ConvertFrom-Json
    $entry=@($metadata.elements)
    if($entry.Count -ne 1){throw 'Ожидался один универсальный APK.'}
    $releasePath=Join-Path $projectRoot 'releases'
    $apk=Join-Path $releasePath "MoiRecepty-$($entry[0].versionName)-demo.apk"
    Copy-Item -LiteralPath (Join-Path $outputPath $entry[0].outputFile) -Destination $apk -Force
    $checksums=Get-ChildItem -LiteralPath $releasePath -Filter 'MoiRecepty-*-demo.apk' -File | Sort-Object Name | ForEach-Object {
        $hash=(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        "$hash  $($_.Name)"
    }
    [System.IO.File]::WriteAllLines((Join-Path $releasePath 'SHA256SUMS.txt'),[string[]]$checksums,[System.Text.UTF8Encoding]::new($false))
    Get-FileHash -LiteralPath $apk -Algorithm SHA256 | Format-List
    if($Install){
        & (Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe') install -r $apk
        if($LASTEXITCODE -ne 0){throw 'Не удалось установить APK. Подключите Android-устройство или эмулятор.'}
        & (Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe') shell am start -n ru.recipe.app/.MainActivity
    }
} finally { Pop-Location }
