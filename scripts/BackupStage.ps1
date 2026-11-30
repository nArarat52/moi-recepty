function New-RecipeBackupStage {
    $script:backupTemp = [IO.Path]::GetFullPath([IO.Path]::GetTempPath())
    $script:backupStage = Join-Path $script:backupTemp ('recipe-backup-' + [guid]::NewGuid().ToString('N'))
    $null = New-Item -ItemType Directory -Path $script:backupStage
    return $script:backupStage
}

function Remove-RecipeBackupStage {
    $target = [IO.Path]::GetFullPath($script:backupStage)
    if ([IO.Path]::GetDirectoryName($target).TrimEnd('\') -eq $script:backupTemp.TrimEnd('\') -and
        [IO.Path]::GetFileName($target) -match '^recipe-backup-[0-9a-f]{32}$') {
        Remove-Item -LiteralPath $target -Recurse -Force
    }
}

function Invoke-RecipeCompose {
    docker compose @args
    if ($LASTEXITCODE -ne 0) { throw "Команда Docker Compose завершилась с кодом $LASTEXITCODE." }
}
