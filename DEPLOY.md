# LojaCarro - Implantação acadêmica

Sistema de catálogo de veículos, autenticação, administração de
estoque, agendamento de test drive e auditoria assíncrona.

## Tecnologias

- Java 17
- Spring Boot 3.5.7
- React e Vite
- MySQL
- RabbitMQ
- JWT

## Código-fonte

- https://github.com/blueray00/lojaCarro_nuvem/tree/feature/trabalho-final
- https://github.com/blueray00/Mensageria

## Pré-requisitos

- Linux com Bash e Java 17.
- MySQL em localhost:3306.
- RabbitMQ em localhost:5672.
- Portas 8080, 8081 e 8082 livres.
- Permissões do usuário aluno no MySQL e RabbitMQ.

## Configuração

Os três serviços utilizam a base raynara e as credenciais
fornecidas pelo professor.

A configuração está em backend/config/application.properties.

O Hibernate cria ou atualiza as tabelas automaticamente.
Caso a criação automática da base não seja permitida,
execute banco.sql com uma conta autorizada.

## Inicialização na AWS

Na raiz do pacote, em um terminal Linux, execute:

```bash
bash iniciar.sh
```

Os serviços serão iniciados na seguinte ordem:

1. Mensageria - porta 8082.
2. LojaUsuario - porta 8081.
3. LojaCarro - porta 8080.

Para encerrar os serviços iniciados pelo script:

```bash
bash parar.sh
```

Os logs ficam em logs/.
As fotografias ficam em backend/IMG/.

## Frontend

A pasta frontend/ contém a aplicação compilada para produção.

Sirva essa pasta na raiz do site utilizando o servidor HTTP
autorizado pelo professor.

O frontend identifica automaticamente o hostname do servidor.

Servidor AWS informado: http://18.231.139.24

APIs previstas:

- http://18.231.139.24:8080/carro
- http://18.231.139.24:8081

As portas precisam estar acessíveis ao navegador.
A origem do frontend deve estar autorizada na configuração CORS.
Não misture frontend HTTPS com APIs HTTP.

## Administrador

E-mail: admin@lojacarro.com

A senha inicial está no arquivo privado de configuração.
A criação automática ocorre quando a conta ainda não existe.

Não publique o arquivo privado de configuração no GitHub.
Preserve a chave JWT entre reinicializações.

## Testes automatizados

- LojaCarro: 118 testes aprovados.
- LojaUsuario: 23 testes aprovados.
- Frontend: 5 testes aprovados.

Total: 146 testes aprovados nesses três módulos.

A Mensageria também passou pelo build e verificação.

## Validação local

Em 09/12/2026 foram validados:

- Inicialização dos três JARs com perfil prod.
- Configuração externa sem utilização da IDE.
- Conexões com MySQL e RabbitMQ.
- Autenticação JWT.
- Integração com o frontend compilado.
- Catálogo, administração e agendamentos.
- Persistência dos registros de auditoria.

A execução diretamente na AWS ainda não foi validada.

## Documentação

Consulte documentacao/ para arquitetura, DER, APIs,
testes, cobertura e evidências de execução.

## Desenvolvimento

Backend:

```bash
./mvnw clean verify
```

Windows:

```powershell
.\mvnw.cmd clean verify
```

Frontend:

```bash
npm ci
npm test
npm run build
```

Configure as variáveis de ambiente correspondentes
aos serviços locais durante o desenvolvimento.
