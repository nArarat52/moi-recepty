param([Parameter(Mandatory=$true)][string]$Backup,[switch]$ConfirmReplace)
$ErrorActionPreference='Stop'
if(-not $ConfirmReplace){throw 'Восстановление заменит текущую БД. После сохранения текущей копии повторите с -ConfirmReplace.'}
$backupPath=(Resolve-Path -LiteralPath $Backup).Path
. (Join-Path $PSScriptRoot 'BackupStage.ps1')
$stage=New-RecipeBackupStage
$remote="/tmp/$([IO.Path]::GetFileName($stage)).dump"
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $bundle=[IO.Path]::GetExtension($backupPath) -eq '.zip'
    $dump=$backupPath
    if($bundle){
        Expand-Archive -LiteralPath $backupPath -DestinationPath $stage
        $dump=Join-Path $stage 'database.dump'
        $expected=(Get-Content -Raw -LiteralPath (Join-Path $stage 'database.sha256')).Trim()
        if((Get-FileHash -LiteralPath $dump -Algorithm SHA256).Hash -ne $expected){throw 'Контрольная сумма БД не совпадает.'}
    } elseif([IO.Path]::GetExtension($backupPath) -ne '.dump'){
        throw 'Ожидался полный пакет .zip или прежний файл .dump с фото BYTEA.'
    }
    Invoke-RecipeCompose stop api
    if($bundle){
        Invoke-RecipeCompose run --rm --no-deps -T --volume "$($stage):/bundle:ro" api python -m app.photo_backup import
    }
    Invoke-RecipeCompose cp $dump "db:$remote"
    Invoke-RecipeCompose exec -T db pg_restore -U recipes -d recipes --clean --if-exists --no-owner --single-transaction $remote
    Invoke-RecipeCompose run --rm --no-deps -T api python -m app.db
    Invoke-RecipeCompose run --rm --no-deps -T api python -m app.photo_backup verify
    Invoke-RecipeCompose up -d --no-deps api
    Write-Host 'База и связанные фотографии восстановлены.'
} finally {
    try { docker compose exec -T db rm -f $remote }
    finally {
        Pop-Location
        Remove-RecipeBackupStage
    }
}
