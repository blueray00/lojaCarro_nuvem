# LojaCarro — implantação acadêmica

Catálogo de veículos, autenticação, administração de estoque, agendamento de test drive e auditoria assíncrona. Java 17, Spring Boot 3.5.7, React/Vite, MySQL e RabbitMQ.

Código: https://github.com/blueray00/lojaCarro_nuvem/tree/feature/trabalho-final e https://github.com/blueray00/Mensageria.

## Implantação

Pré-requisitos: Linux com Bash, Java 17, MySQL e RabbitMQ já disponíveis localmente. Portas 8080, 8081 e 8082 livres. Não altera serviços, usuários ou firewall do servidor. Execute `banco.sql` com uma conta autorizada, caso a base ainda não exista. O Hibernate cria/atualiza tabelas. A conta aluno precisa de permissões na base raynara e no vhost / do RabbitMQ.

Na raiz do pacote, configure no terminal (não grave segredos no Git):

```bash
read -rsp 'Senha MySQL: ' DB_PASSWORD; echo; export DB_PASSWORD
read -rsp 'Senha RabbitMQ: ' RABBITMQ_PASSWORD; echo; export RABBITMQ_PASSWORD
export ADMIN_EMAIL=admin@lojacarro.com
read -rsp 'Senha inicial do admin: ' ADMIN_PASSWORD; echo; export ADMIN_PASSWORD
export JWT_SECRET=$(openssl rand -base64 32)
read -rp 'Origem do frontend (http://host:porta): ' CORS_ALLOWED_ORIGINS
export CORS_ALLOWED_ORIGINS
bash iniciar.sh
```

Use as credenciais fornecidas pelo professor. Para a demonstração local foi usado admin@lojacarro.com; a senha inicial só é aplicada quando o administrador ainda não existe. Preserve a chave JWT entre reinícios em armazenamento seguro. `bash parar.sh` encerra apenas os processos registrados pelo script. Logs em logs/; fotografias em IMG/.

Sirva a pasta frontend/ por meio do servidor HTTP já autorizado pelo professor, na raiz do site. O build preparado anteriormente aponta para http://18.231.139.24:8080/carro e http://18.231.139.24:8081; essas portas precisam estar acessíveis ao navegador. Se o IP ou as portas mudarem, recompile com VITE_API_CARROS_URL e VITE_API_USUARIOS_URL correspondentes. Não misture frontend HTTPS com APIs HTTP. A origem CORS deve corresponder exatamente à URL do frontend. Não há confirmação de URL publicada ou portas AWS disponíveis.

## Desenvolvimento e testes

Na raiz do repositório principal: `./mvnw clean verify` (Windows: `.\mvnw.cmd clean verify`). Na Mensageria, repita o comando. Em frontend/: `npm ci`, `npm test`, `npm run dev -- --port 4200`. Para desenvolvimento, configure as mesmas variáveis de ambiente dos serviços, com URLs locais e CORS http://localhost:4200. Relatórios JaCoCo em target/site/jacoco/ dos módulos instrumentados.

Consulte documentacao/ para arquitetura, DER, APIs e evidências de testes.
