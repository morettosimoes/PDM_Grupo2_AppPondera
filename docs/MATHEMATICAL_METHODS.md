# Métodos matemáticos (como implementados)

**AHP.** `A` n×n, `a_ii=1`, `a_ji=1/a_ij`. Pesos: `GM_i=(∏_j a_ij)^{1/n}` (calculado via logaritmos), `w_i=GM_i/ΣGM`. `λmax=(1/n)Σ(Aw)_i/w_i`, `IC=(λmax−n)/(n−1)`, `RC=IC/RI`, RI = 0; 0; 0,58; 0,90; 1,12; 1,24; 1,32; 1,41; 1,45; 1,49 (n=1…10). Aceita se `RC ≤ 0,10`. n=2 ⇒ RC=0. n<2 ou n>10 ⇒ `DomainException`.
**Par mais inconsistente (RF10).** `e_ij=|ln a_ij − ln(w_i/w_j)|`, i<j; maior e_ij. Informa julgado e `w_i/w_j`. Não altera julgamentos.
**TOPSIS.** `r_ij=x_ij/√Σx_kj²` (coluna nula ⇒ 0 + aviso), `v_ij=w_j r_ij`; benefício: A⁺=máx, A⁻=mín; custo: inverso; `S±` euclidianas; `CCi=S⁻/(S⁺+S⁻)` (soma 0 ⇒ CCi=0 + aviso).
**Ordenação.** CCi decrescente; empate = CCi iguais em 1e-9 ⇒ menor S⁺; persistindo, ordem de entrada (estável). Usa-se CCi arredondado a 1e-9 como chave para manter o comparador transitivo.
**Sensibilidade.** Fixa o peso de um critério e escala os demais proporcionalmente (soma 1). Varre em passos de 0,001 para achar onde o 1º colocado muda.
**Precisão.** `Double`; arredonda só na apresentação (pt-BR).
