# Arquitetura e modelo de dados

```mermaid
flowchart TD
 F[React / Vite] -->|REST JWT| C[LojaCarro :8080]
 F -->|REST| U[LojaUsuario :8081]
 C -->|REST JWT| U
 C --> Q[RabbitMQ raynara.logs]
 U --> Q
 Q --> M[MicroservicoLog :8082]
 M --> R[raynara.logs.resposta.adm]
 R --> C
 C --> D[(MySQL raynara)]
 U --> D
 M --> D
 C --> I[IMG: fotografias]
```

Backend em camadas controller, service, repository, model e DTO/security. Módulos caixa, comissão e vendas integrados ao LojaCarro. JWT HS256 compartilhado, BCrypt e autorização por perfil. O consumidor persiste eventos de auditoria; a mensageria não oferece garantia de entrega transacional por outbox.

## DER do núcleo

```mermaid
erDiagram
 CARRO ||--o{ AGENDAMENTOS : carro_id
 USUARIOS ||..o{ AGENDAMENTOS : cliente_id_logico
 CARRO {
  bigint id PK
  string marca
  string modelo
  string fotografia
  string situacao
  boolean ativo
 }
 USUARIOS {
  bigint id PK
  string nome
  string email
  string senha
  string perfil
  string cargo
 }
 AGENDAMENTOS {
  bigint id PK
  bigint carro_id FK
  bigint cliente_id
  datetime inicio
  datetime fim
  string status
  datetime criado_em
  datetime cancelado_em
 }
```

O vínculo cliente_id é lógico entre serviços, não uma FK JPA para usuarios. O diagrama é parcial, centrado no catálogo e test drive. Outras tabelas: caixas, comissoes, vendas, operacoes_adm e logs_carro. A auditoria registra quemFez, acao, afetado, idAfetado, resultado, detalhes e dataHora.
