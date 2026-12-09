# Relatório de testes

Evidências informadas durante o desenvolvimento: 118 testes LojaCarro, 23 LojaUsuario e 5 frontend, total 146, sem falhas na execução registrada antes das adaptações AWS. Após as adaptações, os dois builds Maven foram informados como BUILD SUCCESS. Não foi feita nova contagem independente nesta preparação.

| Módulo | Instruções | Branches | Linhas | Métodos |
|---|---:|---:|---:|---:|
| LojaCarro | 70,34% | 55,03% | 72,13% | 74,58% |
| LojaUsuario | 73,91% | 38,89% | 75,37% | 86,11% |

Cobertura JaCoCo registrada antes das adaptações; não representa cobertura global nem foi recalculada aqui. Anexar os relatórios HTML/CSV atuais quando disponíveis.

Cenários: CRUD, filtros, imagens inválidas, validações, autenticação, JWT adulterado/expirado, autorização, agendamento, conflito de horários e concorrência. Testes frontend com Vitest e Testing Library. Testes backend usam H2 e isolamento de RabbitMQ; execução manual complementar usa MySQL e RabbitMQ reais.

Em 09/12/2026 os três JARs iniciaram em perfil prod no Windows, nas portas 8080/8081/8082. Administrador inicial criado; usuário informou sucesso no fluxo de cadastro, login, catálogo e agendamento. Auditoria persistida em raynara.logs_carro. Evidência de funcionamento local, não de implantação AWS. Selenium IDE foi utilizado durante desenvolvimento; não se afirma aprovação integral da suíte de aceitação.

Reprodução: mvnw clean verify nos dois repositórios e npm test em frontend. Para auditoria: SELECT * FROM raynara.logs_carro ORDER BY id DESC LIMIT 50;

## Resultados atualizados da compilacao final

Data: 09/12/2026

### Testes automatizados do backend

| Modulo | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| LojaCarro | 118 | 0 | 0 | 0 |
| LojaUsuario | 23 | 0 | 0 | 0 |
| Total | 141 | 0 | 0 | 0 |

Taxa de aprovacao: 100%.

### Cobertura JaCoCo atualizada

| Metrica | LojaCarro | LojaUsuario |
|---|---:|---:|
| Instrucoes | 70,37% | 73,91% |
| Ramificacoes | 55,03% | 38,89% |
| Linhas | 72,15% | 75,37% |
| Metodos | 74,58% | 86,11% |

Os relatorios completos encontram-se em:

- cobertura/loja-carro/index.html
- cobertura/loja-usuario/index.html

Os resultados acima substituem os percentuais anteriores.
A cobertura refere-se exclusivamente aos dois modulos analisados.

