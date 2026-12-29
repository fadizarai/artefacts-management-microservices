# Test de bout en bout via la gateway : powershell -ExecutionPolicy Bypass -File test.ps1
$ErrorActionPreference = "Stop"
$api = "http://localhost:8080/api"
function Post($path, $body) {
    Invoke-RestMethod -Method Post -Uri "$api/$path" -ContentType "application/json" -Body ($body | ConvertTo-Json)
}
function Wait-Until($label, [scriptblock]$test) {
    foreach ($i in 1..60) {
        try { if (& $test) { Write-Host "OK  $label" -ForegroundColor Green; return } } catch {}
        Start-Sleep -Seconds 2
    }
    Write-Host "ECHEC  $label" -ForegroundColor Red; exit 1
}
foreach ($p in "artifacts", "reviews", "deliverables", "client/artifacts/x/comments") {
    Wait-Until "route /api/$p" { Invoke-RestMethod "$api/$p" | Out-Null; $true }
}
$a = Post "artifacts" @{ name = "SRS"; type = "Document"; owner = "amina"; content = "v1" }
$id = $a.id
Post "client/artifacts/$id/validation-requests" @{ message = "Merci de valider" } | Out-Null
Wait-Until "Kafka : demande client recue" { (Invoke-RestMethod "$api/artifacts/$id").requests.Count -ge 1 }
Post "artifacts/$id/submit" @{} | Out-Null
$script:rev = $null
Wait-Until "Kafka : revue creee" {
    $list = Invoke-RestMethod "$api/reviews"
    $script:rev = $list | Where-Object { $_.artifactId -eq $id }
    $null -ne $script:rev
}
$r = $script:rev.id
Post "reviews/$r/start" @{} | Out-Null
Post "reviews/$r/feedbacks" @{ message = "Ajouter un schema" } | Out-Null
$refused = $false
try { Post "reviews/$r/decision" @{ dodSatisfied = $true } | Out-Null } catch { $refused = $true }
Wait-Until "regle P5 : approbation refusee" { $refused }
Post "reviews/$r/feedbacks/0/treat" @{} | Out-Null
Post "reviews/$r/decision" @{ dodSatisfied = $true } | Out-Null
Wait-Until "Kafka : artefact APPROUVE" { (Invoke-RestMethod "$api/artifacts/$id").state -eq "APPROUVE" }
Wait-Until "gRPC : vue client" { (Invoke-RestMethod "$api/client/artifacts/$id").state -eq "APPROUVE" }
$d = Post "deliverables" @{ name = "Release 1"; artifactIds = @($id) }
Wait-Until "gRPC : livrable cree" { $null -ne $d.id }
Write-Host "Tous les tests sont passes." -ForegroundColor Green
