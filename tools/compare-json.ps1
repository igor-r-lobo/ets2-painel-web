<#
  Compara o JSON de telemetria do servidor antigo (C#) com o novo (Java).

  Uso (com o jogo aberto, os dois servidores rodando):
    1. Abra o servidor antigo (porta 25555).
    2. Abra o novo em outra porta:   ets2-painel-web.exe --porta=25560
    3. Rode: powershell -File tools\compare-json.ps1
       (com o jogo PAUSADO, para os valores nao mudarem entre as leituras)

  Mostra os campos que existem so em um dos lados ou que tem valores diferentes.
#>
param(
    [string]$Antigo = 'http://127.0.0.1:25555/api/ets2/telemetry',
    [string]$Novo   = 'http://127.0.0.1:25560/api/ets2/telemetry',
    [double]$Tolerancia = 0.001
)

function Get-Flat($obj, $prefix, $out) {
    if ($null -eq $obj) { $out[$prefix] = $null; return }
    if ($obj -is [System.Management.Automation.PSCustomObject]) {
        foreach ($p in $obj.PSObject.Properties) { Get-Flat $p.Value ($(if ($prefix) { "$prefix.$($p.Name)" } else { $p.Name })) $out }
    } else {
        $out[$prefix] = $obj
    }
}

$a = @{}; $b = @{}
Get-Flat (Invoke-RestMethod $Antigo) '' $a
Get-Flat (Invoke-RestMethod $Novo) '' $b

$diferencas = 0
foreach ($k in ($a.Keys + $b.Keys | Sort-Object -Unique)) {
    if (-not $a.ContainsKey($k)) { Write-Host "SO NO NOVO   $k = $($b[$k])" -ForegroundColor Yellow; continue }
    if (-not $b.ContainsKey($k)) { Write-Host "SO NO ANTIGO $k = $($a[$k])" -ForegroundColor Yellow; $diferencas++; continue }
    $va = $a[$k]; $vb = $b[$k]
    $igual = $false
    if (($va -is [double] -or $va -is [int] -or $va -is [long] -or $va -is [decimal]) -and
        ($vb -is [double] -or $vb -is [int] -or $vb -is [long] -or $vb -is [decimal])) {
        $igual = [math]::Abs([double]$va - [double]$vb) -le [math]::Max($Tolerancia, [math]::Abs([double]$va) * 1e-6)
    } else {
        $igual = ("$va" -eq "$vb")
    }
    if (-not $igual) { Write-Host "DIFERENTE    $k : antigo=$va  novo=$vb" -ForegroundColor Red; $diferencas++ }
}
if ($diferencas -eq 0) { Write-Host 'Sem diferencas (alem de campos novos).' -ForegroundColor Green }
else { Write-Host "$diferencas diferenca(s)." -ForegroundColor Red }
