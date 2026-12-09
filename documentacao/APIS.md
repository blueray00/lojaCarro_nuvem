# APIs REST — referência resumida

Autenticação: `Authorization: Bearer <token>` nas rotas protegidas. JSON, exceto upload multipart. ADMIN administra estoque e agendamentos; CLIENTE gerencia seus próprios agendamentos. Catálogo público.

| Serviço | Método | Rota | Finalidade |
|---|---|---|---|
| 8081 | POST | /auth/cadastro | Cadastro cliente |
| 8081 | POST | /auth/login | Autenticação |
| 8081 | GET | /usuarios | Listagem administrativa |
| 8081 | GET/PUT/DELETE | /usuarios/{id} | Gestão administrativa |
| 8080 | GET | /carro | Catálogo |
| 8080 | GET | /carro/{id} | Detalhes |
| 8080 | GET | /carro/filtrar | Filtros |
| 8080 | GET | /carro/situacao/{situacao} | Consulta por situação |
| 8080 | POST | /carro | Cadastro multipart |
| 8080 | PUT/DELETE | /carro/{id} | Atualização/exclusão lógica |
| 8080 | GET/POST | /carro/{id}/fotografia | Consulta/upload |
| 8080 | GET | /agendamentos/disponibilidade | Horários disponíveis |
| 8080 | POST | /agendamentos | Agendar |
| 8080 | GET | /agendamentos/meus | Agenda do cliente |
| 8080 | PUT | /agendamentos/{id}/cancelar | Cancelamento |
| 8080 | GET | /agendamentos/admin | Agenda administrativa |
| 8080 | PUT | /agendamentos/{id}/realizar | Concluir test drive |
| 8080 | GET/POST | /adm/operacoes | Auditoria administrativa |
| 8080 | GET | /adm/operacoes/{id} | Consultar operação |
| 8080 | POST | /caixas/abrir | Abrir caixa |
| 8080 | GET | /caixas/{id} | Consultar caixa |
| 8080 | POST | /caixas/{id}/entrada ou /saida | Movimentar caixa |
| 8080 | PUT | /caixas/{id}/fechar | Fechar caixa |
| 8080 | POST | /comissoes/calcular | Calcular comissão |
| 8080 | GET | /comissoes/vendedor/{vendedorId} | Consultar comissões |
| 8080 | GET/DELETE | /comissoes/{id} | Consultar/excluir |
| 8080 | GET/POST | /vendas | Listar/cadastrar |
| 8080 | GET/PUT/DELETE | /vendas/{id} | Gestão de venda |

Login recebe email e senha; cadastro recebe nome, email e senha. Cadastro de carro recebe partes carro (JSON) e arquivo (imagem). Consulte controllers e DTOs para contratos completos. Esta referência não substitui uma especificação OpenAPI.
