$auth = "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1"
$api = "http://localhost:9080/api"
$script:fail = 0

function Check($name, $ok) {
  if ($ok) { "OK    $name" } else { $script:fail++; "ECHEC $name" }
}
function New-Token($role) {
  $body = @{email="$([guid]::NewGuid())@test.tn"; password="secret123"; returnSecureToken=$true} | ConvertTo-Json
  $u = Invoke-RestMethod "$auth/accounts:signUp?key=fake" -Method Post -ContentType "application/json" -Body $body
  $claims = @{localId=$u.localId; customAttributes=(@{role=$role} | ConvertTo-Json -Compress)} | ConvertTo-Json
  Invoke-RestMethod "$auth/projects/resources-platform-dev/accounts:update" -Method Post -ContentType "application/json" -Headers @{Authorization="Bearer owner"} -Body $claims | Out-Null
  (Invoke-RestMethod "$auth/accounts:signInWithPassword?key=fake" -Method Post -ContentType "application/json" -Body $body).idToken
}
function Call($method, $url, $token, $data) {
  $p = @{Uri=$url; Method=$method; UseBasicParsing=$true; Headers=@{}}
  if ($token) { $p.Headers.Authorization = "Bearer $token" }
  if ($data) { $p.Body = ($data | ConvertTo-Json); $p.ContentType = "application/json" }
  try { $r = Invoke-WebRequest @p; @{code=[int]$r.StatusCode; body=$r.Content} }
  catch { @{code=[int]$_.Exception.Response.StatusCode; body=""} }
}

$admin = New-Token "ADMIN"
$collab = New-Token "COLLABORATOR"
$res = @{name="E2E"; type="HUMAN"; unitCost=20}

Check "sans jeton : 401" ((Call Post "$api/resources" $null $res).code -eq 401)
Check "collaborateur : 403" ((Call Post "$api/resources" $collab $res).code -eq 403)
$r = Call Post "$api/resources" $admin $res
Check "creation ressource : 201" ($r.code -eq 201)

$a = @{resourceId=($r.body | ConvertFrom-Json).id; taskId="T1"; projectId="P1"; startDate="2027-04-05"; endDate="2027-04-09"; percentage=75}
Check "affectation : 201" ((Call Post "$api/allocations" $admin $a).code -eq 201)
Check "surcharge refusee : 409" ((Call Post "$api/allocations" $admin $a).code -eq 409)

Start-Sleep -Seconds 3
Check "rapport : 200" ((Call Get "http://localhost:8083/api/reports/dashboard?from=2027-04-05&to=2027-04-09" $admin $null).code -eq 200)
Check "notifications : 200" ((Call Get "http://localhost:8084/api/notifications" $admin $null).code -eq 200)

"$script:fail echec(s)"
exit $script:fail