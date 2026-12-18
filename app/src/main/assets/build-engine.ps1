param(
    [string]$Source = ".local/src/Pikafish-Pikafish-2026-09-06/src",
    [string]$Ndk = "$env:LOCALAPPDATA/Android/Sdk/ndk/25.1.8937393"
)
$ErrorActionPreference = 'Stop'
$files = Get-ChildItem -LiteralPath $Source -File -Recurse |
    Where-Object { $_.Extension -in '.cpp','.S' -and $_.Directory.Name -ne 'universal' }
$compiler = Join-Path $Ndk 'toolchains/llvm/prebuilt/windows-x86_64/bin/clang++.exe'
foreach ($abi in 'x86_64','arm64-v8a') {
    $dir = "app/src/main/jniLibs/$abi"
    if (!(Test-Path $dir)) { New-Item -ItemType Directory $dir | Out-Null }
    $flags = if ($abi -eq 'x86_64') {
        '--target=x86_64-linux-android26','-DUSE_SSE2','-DUSE_SSSE3','-DUSE_SSE41','-DUSE_POPCNT','-msse4.2','-mpopcnt'
    } else {
        '--target=aarch64-linux-android26','-DUSE_NEON=8','-DUSE_POPCNT'
    }
    & $compiler @flags -O3 -std=c++17 -fno-exceptions -DNDEBUG -DIS_64BIT -static-libstdc++ '-Wl,-z,max-page-size=16384' -s $files.FullName -o "$dir/libpikafish.so"
    if ($LASTEXITCODE -ne 0) { throw "编译失败 $abi" }
    Write-Output "完成 $abi"
}
