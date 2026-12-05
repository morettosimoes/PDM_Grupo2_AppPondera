# Modelo de dados

## Domínio (`:core`)
`Category`, `Criterion(type BENEFIT|COST)`, `Product`, `ProductValue(productId, criterionId, value)`, `Judgment(i<j, value 1..9, favorsFirst)`, `AhpResult`, `EvaluationResult(product, S⁺, S⁻, CCi, rank)`, `EvaluationInput`/`EvaluationReport`.
Os valores **não** são campos fixos de `Product`: no app ficam em `CategoryData.values[produto][critério]`.

## JSON do catálogo
```json
{ "version": 1,
  "categories": [ {
    "id": "notebooks", "name": "...", "description": "...", "icon": "laptop|phone", "demonstrative": true,
    "criteria": [ { "id": "preco", "code": "C2", "name": "Preço", "type": "COST", "unit": "R$", "description": "" } ],
    "products": [ { "id": "nb_a", "name": "...", "model": "...", "manufacturer": "...", "description": "...",
                    "imageUrl": null, "values": { "preco": 11800, "...": 0 } } ] } ] }
```
Validação (`CatalogMapper`): 2–10 critérios únicos, ≥ 2 produtos únicos, tipo válido, valor presente, finito e ≥ 0 para todo par produto×critério. JSON inválido nunca vai ao cache.

## Persistência (Room)
- `catalog_cache`: último JSON remoto válido (texto).
- `evaluations`: data, categoria, vencedor, RC e `snapshotJson` (critérios, produtos, valores e julgamentos). Reabrir **recalcula** do snapshot; independe do catálogo atual.
