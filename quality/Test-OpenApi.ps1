$ErrorActionPreference = "Stop"

$services = @(
    @{
        Name = "Clientes"
        Url = "http://localhost:8085/docs/clientes"
        Paths = @{
            "/auth/login" = @("post")
            "/auth/register" = @("post")
            "/clientes" = @("get", "post")
            "/clientes/{codigo}" = @("get", "put", "delete")
        }
    },
    @{
        Name = "Produtos"
        Url = "http://localhost:8085/docs/produtos"
        Paths = @{
            "/produtos" = @("get", "post")
            "/produtos/{codigo}" = @("get", "put", "delete")
        }
    },
    @{
        Name = "Pedidos"
        Url = "http://localhost:8085/docs/pedidos"
        Paths = @{
            "/pedidos" = @("post")
            "/pedidos/{codigo}" = @("get")
            "/pedidos/{codigo}/pagamento" = @("get")
        }
    },
    @{
        Name = "Pagamentos"
        Url = "http://localhost:8085/docs/pagamentos"
        Paths = @{
            "/pagamentos" = @("post")
            "/pagamentos/{id}" = @("get")
            "/pagamentos/sandbox/{id}/aprovar" = @("post")
            "/pagamentos/sandbox/{id}/recusar" = @("post")
            "/pagamentos/sandbox/{id}/cancelar" = @("post")
        }
    }
)

$failures = [System.Collections.Generic.List[string]]::new()
$total = 0

foreach ($service in $services) {

    Write-Host "`nAuditoria: $($service.Name)" -ForegroundColor Cyan

    try {
        $spec = Invoke-RestMethod -Uri $service.Url
    }
    catch {
        $failures.Add("$($service.Name): OpenAPI indisponivel")
        continue
    }

    if (-not $spec.openapi) {
        $failures.Add("$($service.Name): documento OpenAPI invalido")
        continue
    }

    foreach ($path in $service.Paths.Keys) {

        foreach ($method in $service.Paths[$path]) {

            $total++

            $endpoint = "$($method.ToUpper()) $path"

            $pathItem = $spec.paths.PSObject.Properties[$path]

            if (-not $pathItem) {
                $failures.Add("$endpoint - rota ausente")
                continue
            }

            $operationProperty = $pathItem.Value.PSObject.Properties[$method]

            if (-not $operationProperty) {
                $failures.Add("$endpoint - metodo ausente")
                continue
            }

            $operation = $operationProperty.Value
            $before = $failures.Count

            if (-not $operation.summary) {
                $failures.Add("$endpoint - sem summary")
            }

            if (-not $operation.description) {
                $failures.Add("$endpoint - sem description")
            }

            if (-not $operation.operationId) {
                $failures.Add("$endpoint - sem operationId")
            }

            if (-not $operation.responses) {
                $failures.Add("$endpoint - sem responses")
            }

            $isPublic = $path -in @(
                "/auth/login",
                "/auth/register"
            )

            if (-not $isPublic) {

                $security = @($operation.security)

                if ($null -eq $operation.security) {
                    $security = @($spec.security)
                }

                $hasBearer = @(
                    $security | Where-Object {
                        $_ -and
                        $_.PSObject.Properties.Name -contains "bearerAuth"
                    }
                ).Count -gt 0

                if (-not $hasBearer) {
                    $failures.Add("$endpoint - sem bearerAuth")
                }
            }

            $routeParameters = [regex]::Matches(
                $path,
                '\{([^}]+)\}'
            )

            foreach ($parameter in $routeParameters) {

                $name = $parameter.Groups[1].Value

                $parameters = @($operation.parameters) +
                              @($pathItem.Value.parameters)

                $documented = $parameters | Where-Object {
                    $_.name -eq $name -and
                    $_.in -eq "path" -and
                    $_.required -eq $true
                }

                if (-not $documented) {
                    $failures.Add(
                        "$endpoint - parametro $name nao documentado"
                    )
                }
            }

            if ($method -in @("post", "put", "patch") -and
                $path -notlike "/pagamentos/sandbox/*") {

                $body = $operation.requestBody.content.'application/json'

                if (-not $body.schema) {
                    $failures.Add("$endpoint - sem schema de requisicao")
                }

                if (-not $body.example -and -not $body.examples) {
                    $failures.Add("$endpoint - sem exemplo de requisicao")
                }
            }

            if ($operation.responses) {

                $successResponses = @(
                    $operation.responses.PSObject.Properties |
                    Where-Object { $_.Name -match '^2\d\d$' }
                )

                if ($successResponses.Count -eq 0) {
                    $failures.Add("$endpoint - sem resposta de sucesso")
                }

                foreach ($response in $successResponses) {

                    if ($response.Name -eq "204") {
                        continue
                    }

                    if ($path -eq "/auth/register") {
                        continue
                    }

                    $json = $response.Value.content.'application/json'

                    if (-not $json.schema) {
                        $failures.Add(
                            "$endpoint - resposta sem schema"
                        )
                    }

                    if (-not $json.example -and -not $json.examples) {
                        $failures.Add(
                            "$endpoint - resposta sem exemplo explicito"
                        )
                    }
                }
            }

            if ($failures.Count -eq $before) {
                Write-Host "[OK] $endpoint" -ForegroundColor Green
            }
            else {
                Write-Host "[FALHA] $endpoint" -ForegroundColor Red
            }
        }
    }
}

Write-Host "`n===== RESULTADO DA AUDITORIA ====="
Write-Host "Operacoes analisadas: $total"
Write-Host "Problemas encontrados: $($failures.Count)"

if ($failures.Count -gt 0) {

    foreach ($failure in $failures) {
        Write-Host "- $failure" -ForegroundColor Red
    }

    exit 1
}

Write-Host "AUDITORIA APROVADA" -ForegroundColor Green
exit 0