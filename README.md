# Projeto-SIC---PS
Repositório do projeto da disciplina de Programação de Sistemas (UFPel). Implementação em Java de um simulador para o computador hipotético SIC/XE, incluindo executor e interface visual.

## Interface integrada

No IntelliJ, abra a pasta do projeto, configure o JDK 21 e marque a raiz como Sources Root se necessário. Execute o método main da classe `interfacegrafica.InterfaceIntegrada`. A pasta de trabalho deve ser a raiz do projeto.

Pelo terminal (PowerShell, na raiz):

```powershell
$fontes = Get-ChildItem -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $fontes
java -cp out interfacegrafica.InterfaceIntegrada
```

Para demonstrar, clique em Abrir demonstração, Processar Macros, Montar, Ligar, Carregar e Executar Tudo. O acumulador A termina em 15 (hexadecimal 00000F), em 56 passos. As abas guardam os resultados das etapas. Use Próximo Passo para acompanhar os registradores e a memória.

## Limitações conhecidas

O objeto produzido pela interface contém H/T/E, sem M/D/R. O ligador aceita registros M/D/R de objetos externos, mas o montador não os gera; portanto não há suporte completo à relocação de referências absolutas e ligação entre fontes Assembly. O executor também não implementa todas as instruções da tabela MOT. LTORG não implementa uma tabela de literais. A demonstração integrada usa apenas o subconjunto suportado. Não confundir a execução bem-sucedida desse exemplo com validação de toda a arquitetura.
