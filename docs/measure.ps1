# T10 성능 측정 스크립트
# 사용법: .\measure.ps1 -BaseUrl http://localhost:8080 -BuildingId 1 -AreaGroup 30 -Iterations 100

param(
    [string]$BaseUrl = "http://localhost:8080",
    [long]$BuildingId = 1,
    [int]$AreaGroup = 30,
    [int]$Iterations = 100
)

function Measure-Endpoint {
    param(
        [string]$Name,
        [string]$Url,
        [int]$N
    )

    $times = @()
    for ($i = 0; $i -lt $N; $i++) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        try {
            Invoke-RestMethod -Uri $Url -Method GET -ErrorAction Stop | Out-Null
        } catch {}
        $sw.Stop()
        $times += $sw.Elapsed.TotalMilliseconds
    }

    $sorted = $times | Sort-Object
    $avg = ($times | Measure-Object -Average).Average
    $p95 = $sorted[[math]::Floor($N * 0.95)]
    $min = $sorted[0]
    $max = $sorted[-1]

    [PSCustomObject]@{
        Endpoint = $Name
        "Avg(ms)" = [math]::Round($avg, 1)
        "P95(ms)" = [math]::Round($p95, 1)
        "Min(ms)" = [math]::Round($min, 1)
        "Max(ms)" = [math]::Round($max, 1)
        Count     = $N
    }
}

Write-Host "=== 성능 측정 시작 (서버: $BaseUrl) ===" -ForegroundColor Cyan
Write-Host "빌딩 ID: $BuildingId, 면적 구간: $AreaGroup, 반복: $Iterations`n"

$endpoints = @(
    @{ Name="A-03 위험 목록"; Url="$BaseUrl/api/buildings/risky?minRatio=60&page=0&size=20" },
    @{ Name="A-05 건물 상세"; Url="$BaseUrl/api/buildings/$BuildingId" },
    @{ Name="A-06 월별 추이"; Url="$BaseUrl/api/buildings/$BuildingId/monthly?areaGroup=$AreaGroup" }
)

$results = @()
foreach ($ep in $endpoints) {
    Write-Host "측정 중: $($ep.Name) ..." -NoNewline
    $results += Measure-Endpoint -Name $ep.Name -Url $ep.Url -N $Iterations
    Write-Host " 완료"
}

Write-Host "`n=== 결과 ===" -ForegroundColor Green
$results | Format-Table -AutoSize
