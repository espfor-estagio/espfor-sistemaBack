# Planejamento em 6 Etapas — Backend ESPFOR (Spring Boot + REST + SQLite 3)

Este planejamento detalha a construção incremental da API REST do sistema **ESPFOR** (plataforma de gestão acadêmica, administrativa e de eventos educacionais na área da saúde), baseado nas **53 histórias de usuário** distribuídas nos 6 perfis do documento [Requisitos do Prototipo ESPFOR.pdf](file:///mnt/HDD/Projetos/espfor-sistemaBack/Requisitos%20do%20Prototipo%20ESPFOR.pdf).

---

## 1. Diagnóstico do Projeto Atual e Diretrizes Técnicas

A inspeção do workspace identificou um esqueleto Gradle/Spring Boot já criado em `demo/`:

- **Configuração atual ([build.gradle](file:///mnt/HDD/Projetos/espfor-sistemaBack/demo/build.gradle)):** Java 21, Spring Boot `4.2.0`, pacotes base em `com.espfor.demo` (`controller`, `dto`, `exception`, `model`, `repository`, `service`), com starters `data-jpa`, `security`, `validation`, `webmvc` e `lombok`.
- **Ajuste obrigatório de banco:** o projeto atualmente declara `runtimeOnly 'org.postgresql:postgresql'`. Na **Etapa 1**, essa dependência será substituída pelo ecossistema **SQLite 3** (`org.xerial:sqlite-jdbc` + `org.hibernate.orm:hibernate-community-dialects`).

> [!IMPORTANT]
> **Boas práticas obrigatórias para SQLite 3 em API REST com Spring Boot/JPA**
> 1. **Integridade referencial:** habilitar `PRAGMA foreign_keys = ON` na abertura de cada conexão (desabilitado por padrão no SQLite).
> 2. **Concorrência e locks:** habilitar `PRAGMA journal_mode = WAL` e `PRAGMA busy_timeout = 5000`, ajustando o HikariCP (pool enxuto / escrita serializada) para evitar `SQLITE_BUSY`.
> 3. **Evolução de schema:** usar **Flyway** (`flyway-core`) com migrations SQL explícitas (`V1__...`, `V2__...`) e `spring.jpa.hibernate.ddl-auto=validate`, evitando fragilidades do `ddl-auto=update` com `ALTER TABLE` no SQLite.
> 4. **Chaves primárias e datas:** usar `INTEGER PRIMARY KEY AUTOINCREMENT` (`GenerationType.IDENTITY`) e padronizar datas/horários em ISO-8601 (`TEXT`) para garantir ordenação e filtros `BETWEEN` consistentes nos relatórios.
> 5. **Arquivos fora do `.db`:** armazenar uploads (RG/CNH, materiais didáticos, slides, logo institucional e PDFs emitidos) em diretório local versionado por UUID (`./storage/...`), guardando apenas os metadados e o caminho relativo no SQLite.

### Visão Geral da Jornada em 6 Etapas

```mermaid
flowchart LR
    E1["Etapa 1<br/>Fundacao, SQLite 3,<br/>JWT/RBAC e Cadastros"] --> E2["Etapa 2<br/>Documentos, Projetos,<br/>Cursos e Turmas"]
    E2 --> E3["Etapa 3<br/>Sala de Aula:<br/>Frequencia, Notas e Materiais"]
    E1 --> E4["Etapa 4<br/>Eventos, Palestras,<br/>Inscricao e PIN"]
    E3 --> E5["Etapa 5<br/>Modelos, Certificados PDF<br/>e Notificacoes"]
    E4 --> E5
    E5 --> E6["Etapa 6<br/>Dashboards, Relatorios,<br/>Auditoria e Testes E2E"]
```

### Modelo Conceitual de Dados (SQLite 3)

```mermaid
erDiagram
    USUARIOS ||--o{ DOCUMENTOS_IDENTIFICACAO : envia
    USUARIOS ||--o{ INSCRICOES_CURSOS : solicita
    USUARIOS ||--o{ MATRICULAS_TURMAS : cursa
    USUARIOS ||--o{ INSCRICOES_PALESTRAS : inscreve_se
    USUARIOS ||--o{ NOTIFICACOES : recebe
    USUARIOS ||--o{ AUDIT_LOGS : executa

    UNIDADES_SAUDE ||--o{ USUARIOS : vincula
    UNIDADES_SAUDE ||--o{ INSCRICOES_PALESTRAS : selecionada_em
    CATEGORIAS_PROFISSIONAIS ||--o{ USUARIOS : classifica
    TIPOS_AVALIACAO ||--o{ TURMAS : configura

    PROJETOS ||--o{ CURSOS : agrupa
    CURSOS ||--o{ INSCRICOES_CURSOS : recebe
    CURSOS ||--o{ TURMAS : possui
    TURMAS ||--o{ MATRICULAS_TURMAS : contem
    TURMAS ||--o{ FREQUENCIAS : registra
    TURMAS ||--o{ NOTAS : avalia
    TURMAS ||--o{ MATERIAIS_CURSO : disponibiliza

    PALESTRAS ||--o{ INSCRICOES_PALESTRAS : possui
    PALESTRAS ||--o{ MATERIAIS_PALESTRA : disponibiliza

    MODELOS_DOCUMENTO ||--o{ SOLICITACOES_DOCUMENTO : gera
    CURSOS ||--o{ SOLICITACOES_DOCUMENTO : refere_se
    PALESTRAS ||--o{ CERTIFICADOS_PALESTRA : emite
```

---

## 2. Detalhamento das Seis Etapas

---

### Etapa 1 — Fundação Arquitetural, SQLite 3, Segurança JWT/RBAC, Usuários e Configurações Globais

**Objetivo:** estabelecer a base técnica da API REST com SQLite 3, autenticação stateless (JWT), controle de acesso para os 6 perfis, seed do Administrador inicial, fluxo de auto-cadastro/aprovação de usuários, tabelas auxiliares e parâmetros institucionais globais.

**Histórias de Usuário cobertas (12 HUs + base transversal de auditoria):**
- **Administrador:** `HUadm-01`, `HUadm-02`, `HUadm-03`, `HUadm-04`, `HUadm-05` *(+ infraestrutura de gravação para `HUadm-06`)*
- **Aluno:** `HUal-01`, `HUal-02`
- **Palestrante:** `HUpa01`, `HUpa02`, `HUpa07`
- **Coordenador:** `HUco-09`
- **Professor:** `HUpr-04`

**Entregas Técnicas:**
1. **Setup SQLite 3 e Infraestrutura REST:**
   - Substituir PostgreSQL por `sqlite-jdbc`, `hibernate-community-dialects`, `flyway-core`, biblioteca JWT (`jjwt` ou `oauth2-resource-server`) e `springdoc-openapi` no [build.gradle](file:///mnt/HDD/Projetos/espfor-sistemaBack/demo/build.gradle).
   - Configurar `DataSource` SQLite em [application.properties](file:///mnt/HDD/Projetos/espfor-sistemaBack/demo/src/main/resources/application.properties) com `PRAGMA foreign_keys = ON`, `journal_mode = WAL`, `busy_timeout = 5000`, CORS para o frontend e `@RestControllerAdvice` padronizado (`ProblemDetail`).
   - Criar `FileStorageService` (upload/download com validação de extensão, tamanho e proteção contra path traversal) e `AuditService` (gravação de eventos críticos com autor, ação, entidade, ID alvo, resumo e timestamp).
2. **Migrations Flyway (`V1__fundacao_usuarios_e_configuracoes.sql`):**
   - `unidades_saude`, `categorias_profissionais`, `tipos_avaliacao` (com flag `ativo`).
   - `usuarios` (id, nome, email único, cpf único, senha_hash BCrypt, telefone, perfil `ENUM[ADMIN, COORDENADOR, SECRETARIA, PROFESSOR, PALESTRANTE, ALUNO]`, status `ENUM[PENDENTE, ATIVO, RECUSADO, BLOQUEADO]`, unidade_saude_id, categoria_profissional_id, timestamps).
   - `parametros_institucionais` (singleton: nome_instituicao, logo_path, nome_diretor, cargo_diretor, assinatura_path, template_cabecalho, template_rodape).
   - `audit_logs` (id, autor_id, acao, entidade, entidade_id, detalhes_json, criado_em).
3. **Seed Inicial e Segurança:**
   - `DataSeeder` (`ApplicationRunner`) criando o Administrador inicial via variáveis de ambiente/properties quando a base estiver vazia (`HUadm-01`).
   - Autenticação `POST /api/auth/login` (rejeitando usuários `PENDENTE`, `RECUSADO` ou `BLOQUEADO`) e auto-cadastro `POST /api/auth/register` aceitando `ALUNO`, `PROFESSOR` e `PALESTRANTE` com status inicial `PENDENTE`.
   - `@EnableMethodSecurity` com `@PreAuthorize` segregando os 6 perfis.

**Principais Endpoints REST:**
| Método | Endpoint | Perfis Permitidos | HUs |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Público | `HUadm-01`, `HUal-02`, `HUpa02` |
| `POST` | `/api/auth/register` | Público | `HUal-01`, `HUpa01`, `HUco-09` |
| `GET/PUT` | `/api/perfil` e `PATCH /api/perfil/senha` | Todos autenticados | `HUpr-04`, `HUpa07` |
| `GET/POST/PUT` | `/api/admin/usuarios` | `ADMIN` | `HUadm-02` |
| `PATCH` | `/api/admin/usuarios/{id}/status`, `.../perfil`, `.../redefinir-senha` | `ADMIN` | `HUadm-03` |
| `GET/PATCH` | `/api/cadastros/pendentes`, `.../{id}/aprovar`, `.../{id}/recusar` | `COORDENADOR`, `SECRETARIA` (alunos) | `HUco-09`, `HUal-01` |
| `GET/PUT` | `/api/admin/parametros-institucionais` + upload de logo/assinatura | `ADMIN` (escrita), autenticados (leitura básica) | `HUadm-04` |
| `CRUD` | `/api/auxiliares/{unidades-saude,categorias-profissionais,tipos-avaliacao}` | `ADMIN` (escrita), autenticados/público conforme cadastro (leitura) | `HUadm-05` |

**Critério de conclusão da etapa:** login do Admin seed funcional, auto-cadastro bloqueado até aprovação, aprovação gravada em `audit_logs` e testes de segurança validando `401`/`403` por perfil.

---

### Etapa 2 — Validação Documental, Projetos, Cursos, Inscrições e Enturmação

**Objetivo:** implementar todo o fluxo de oferta acadêmica e matrícula — envio e validação de documentos de identificação, gestão de projetos e cursos, inscrições de alunos com aprovação por limite de vagas e criação/gerenciamento de turmas.

**Histórias de Usuário cobertas (14 HUs):**
- **Aluno:** `HUal-03`, `HUal-04`
- **Coordenador:** `HUco-02`, `HUco-03`, `HUco-04`, `HUco-05`, `HUco-06`, `HUco-07`, `HUco-08`, `HUco-10`
- **Secretária:** `HUse-01`, `HUse-02`, `HUse-03`, `HUse-04`

**Entregas Técnicas:**
1. **Migrations Flyway (`V2__documentos_projetos_cursos_turmas.sql`):**
   - `documentos_identificacao` (id, aluno_id, tipo `RG|CNH|OUTRO`, arquivo_path, nome_original, status `PENDENTE|VALIDADO|RECUSADO`, justificativa_recusa, analisado_por_id, analisado_em).
   - `projetos` (id, nome, responsavel, descricao, data_inicio, data_fim).
   - `cursos` (id, projeto_id nullable, nome, carga_horaria, quantidade_vagas, descricao_catalogo, data_inicio, data_fim, dias_horarios, inscricao_inicio, inscricao_fim, ativo).
   - `inscricoes_cursos` (id, curso_id, aluno_id, status `PENDENTE|APROVADA|RECUSADA`, justificativa_recusa, analisado_por_id, analisado_em; `UNIQUE(curso_id, aluno_id)`).
   - `turmas` (id, curso_id, professor_id, tipo_avaliacao_id, nome, dias_semana, horarios, sala_ambiente, data_inicio, data_fim, limite_vagas).
   - `matriculas_turmas` (id, turma_id, aluno_id, inscricao_id, matriculado_em; `UNIQUE(turma_id, aluno_id)`).
2. **Regras de Negócio Críticas:**
   - **Validação documental (`HUal-03`, `HUco-10`, `HUse-04`):** aluno pode enviar/reenviar documento em caso de recusa; aprovação ou recusa exige auditoria (`AuditService`).
   - **Controle de vagas transacional (`HUal-04`, `HUse-02`):** inscrição só é aceita dentro do período de inscrição do curso; aprovação pela Secretária verifica atomicamente `aprovadas < curso.quantidade_vagas` e regularidade documental do aluno.
   - **Enturmação (`HUco-06`, `HUco-08`):** criação de turma puxa automaticamente candidatos com inscrição `APROVADA` ainda não alocados no curso; alocação manual valida que o aluno está aprovado no curso e que `matriculados < turma.limite_vagas`.
   - **Segregação de permissões (`HUse-01`, `HUse-03`):** Secretária possui apenas `GET` em projetos, cursos e turmas, sem permissão para criar ou alterar.

**Principais Endpoints REST:**
| Método | Endpoint | Perfis Permitidos | HUs |
| :--- | :--- | :--- | :--- |
| `POST/GET` | `/api/alunos/me/documentos` | `ALUNO` | `HUal-03` |
| `GET/PATCH` | `/api/documentos-identificacao`, `.../{id}/arquivo`, `.../{id}/validar`, `.../{id}/recusar` | `COORDENADOR`, `SECRETARIA` | `HUco-10`, `HUse-04` |
| `CRUD` | `/api/projetos` + `POST/DELETE /api/projetos/{id}/cursos/{cursoId}` | `COORDENADOR` (escrita), `SECRETARIA` (leitura) | `HUco-02`, `HUco-03`, `HUse-01` |
| `CRUD` | `/api/cursos` + `PATCH /api/cursos/{id}/periodo-inscricao` | `COORDENADOR` (escrita), `SECRETARIA`/`ALUNO` (leitura/catálogo) | `HUco-04`, `HUco-05`, `HUse-01` |
| `POST/GET` | `/api/cursos/{id}/inscricoes`, `/api/alunos/me/inscricoes` | `ALUNO` | `HUal-04` |
| `GET/PATCH` | `/api/inscricoes`, `.../{id}/aprovar`, `.../{id}/recusar` | `SECRETARIA` | `HUse-02` |
| `CRUD` | `/api/cursos/{cursoId}/turmas`, `/api/turmas?cursoId=...`, `.../alunos-aprovados-disponiveis` | `COORDENADOR` (escrita), `SECRETARIA`/`PROFESSOR` (leitura) | `HUco-06`, `HUco-07`, `HUse-03` |
| `POST/DELETE` | `/api/turmas/{turmaId}/alunos/{alunoId}` | `COORDENADOR` | `HUco-08` |

**Critério de conclusão da etapa:** fluxo ponta a ponta validado (aluno envia RG -> secretaria valida -> aluno se inscreve -> secretaria aprova respeitando vagas -> coordenador cria turma e aloca alunos), com testes garantindo bloqueio de excesso de vagas e acesso somente leitura da Secretária em projetos/cursos.

---

### Etapa 3 — Execução Acadêmica em Sala de Aula (Frequências, Notas e Materiais Didáticos)

**Objetivo:** entregar toda a operação pedagógica de sala de aula entre Professores e Alunos matriculados, produzindo os indicadores de desempenho que depois alimentam a emissão de certificados.

**Histórias de Usuário cobertas (5 HUs):**
- **Professor:** `HUpr-01`, `HUpr-02`, `HUpr-03`
- **Aluno:** `HUal-05`, `HUal-07`

**Entregas Técnicas:**
1. **Migrations Flyway (`V3__execucao_academica.sql`):**
   - `frequencias` (id, turma_id, aluno_id, data_aula, presente `INTEGER 0|1`, observacao, registrado_por_id, atualizado_em; `UNIQUE(turma_id, aluno_id, data_aula)`).
   - `notas` (id, turma_id, aluno_id, tipo_avaliacao_id, descricao_avaliacao, valor_numerico, conceito, observacao, lancado_por_id, lancado_em).
   - `materiais_curso` (id, curso_id, turma_id, titulo, descricao, arquivo_path, nome_original, content_type, tamanho_bytes, enviado_por_id, criado_em).
2. **Regras de Negócio e Segurança (Anti-IDOR):**
   - **Frequência em lote (`HUpr-01`):** endpoint recebe lista de presenças para uma `(turmaId, dataAula)`, permitindo registro inicial e retificação idempotente (upsert).
   - **Notas alinhadas ao Tipo de Avaliação (`HUpr-02`):** validar que o lançamento respeita o `tipo_avaliacao` configurado na turma (ex.: nota numérica de 0 a 10, conceito A–E ou Apto/Inapto).
   - **Isolamento de acesso:** Professor só atua nas turmas às quais está vinculado; Aluno só consulta frequências, notas e baixa materiais das turmas em que possui registro em `matriculas_turmas`.
   - **Resumo de desempenho (`HUal-05`):** retornar por curso/turma o histórico de datas, total de presenças/faltas, percentual de frequência calculado e lista de notas.

**Principais Endpoints REST:**
| Método | Endpoint | Perfis Permitidos | HUs |
| :--- | :--- | :--- | :--- |
| `GET/PUT` | `/api/professor/turmas/{turmaId}/frequencias?data=YYYY-MM-DD` | `PROFESSOR` (da turma) | `HUpr-01` |
| `GET/POST/PUT` | `/api/professor/turmas/{turmaId}/notas` | `PROFESSOR` (da turma) | `HUpr-02` |
| `POST/GET/DELETE` | `/api/professor/turmas/{turmaId}/materiais` | `PROFESSOR` (da turma) | `HUpr-03` |
| `GET` | `/api/alunos/me/desempenho` (discriminado por curso/turma) | `ALUNO` | `HUal-05` |
| `GET` | `/api/alunos/me/turmas/{turmaId}/materiais` e `.../{materialId}/download` | `ALUNO` (matriculado) | `HUal-07` |

**Critério de conclusão da etapa:** professor lança chamadas, notas e anexa arquivos; aluno consulta seu boletim com percentual de frequência e baixa os materiais; testes confirmam que um aluno não matriculado recebe `403` ao tentar baixar material de outra turma.

---

### Etapa 4 — Gestão de Eventos Científicos, Palestras, Materiais e Controle de Presença via PIN

**Objetivo:** implementar o ciclo completo das palestras — cadastro pela Secretária, vitrine e inscrição rápida pelo Aluno, painel e slides do Palestrante, além do mecanismo de confirmação de presença via Código PIN único por CPF e validação manual.

**Histórias de Usuário cobertas (7 HUs):**
- **Secretária:** `HUse-09`, `HUse-11`
- **Aluno:** `HUal-09`, `HUal-10`, `HUal-11`
- **Palestrante:** `HUpa03`, `HUpa04`

**Entregas Técnicas:**
1. **Migrations Flyway (`V4__palestras_inscricoes_e_pin.sql`):**
   - `palestras` (id, titulo, descricao, data_evento, horario_inicio, horario_fim, local_ou_link, limite_vagas, banner_path, palestrante_id, status `RASCUNHO|ABERTA|EM_ANDAMENTO|ENCERRADA|CANCELADA`, codigo_pin, pin_liberado `INTEGER 0|1`, pin_atualizado_em, criado_por_id, criado_em).
   - `inscricoes_palestras` (id, palestra_id, aluno_id, cpf_aluno, unidade_saude_id, status_presenca `INSCRITO|PRESENTE|AUSENTE`, confirmado_via_pin `INTEGER 0|1`, confirmado_em, validado_manualmente_por_id; `UNIQUE(palestra_id, aluno_id)` e `UNIQUE(palestra_id, cpf_aluno)`).
   - `materiais_palestra` (id, palestra_id, titulo, descricao, arquivo_path, nome_original, tamanho_bytes, enviado_por_id, criado_em).
2. **Regras de Negócio Críticas:**
   - **Vínculo de palestrante (`HUse-09`):** somente usuários com perfil `PALESTRANTE` e status `ATIVO` podem ser vinculados.
   - **Mini banners no Dashboard (`HUal-09`):** listar apenas palestras com status `ABERTA`, data futura/vigente e indicação de vagas restantes e se o aluno já está inscrito.
   - **Inscrição rápida (`HUal-10`):** endpoint `GET /api/alunos/me/dados-inscricao-rapida` pré-carrega os dados do aluno para o modal; `POST /api/palestras/{id}/inscricoes` recebe apenas `unidadeSaudeId`, valida limite de vagas atomicamente e grava o `cpf_aluno` no momento da inscrição.
   - **Presença via PIN (`HUal-11`, `HUse-11`):**
     - Secretária gera/regenera o PIN (ex.: 6 caracteres alfanuméricos) e alterna `pinLiberado` (`true`/`false`).
     - Aluno envia o PIN; o serviço valida: inscrição existente, `pinLiberado == true`, PIN correspondente e **ainda não confirmado para o CPF logado** (garantido em aplicação + índice único no SQLite).
     - Secretária pode consultar lista completa de inscritos e ajustar manualmente presenças para `PRESENTE` ou `AUSENTE`.

**Principais Endpoints REST:**
| Método | Endpoint | Perfis Permitidos | HUs |
| :--- | :--- | :--- | :--- |
| `CRUD` | `/api/palestras` (+ upload de banner) | `SECRETARIA` (escrita), autenticados (leitura filtrada) | `HUse-09` |
| `GET` | `/api/alunos/me/dashboard/palestras-abertas` | `ALUNO` | `HUal-09` |
| `POST` | `/api/palestras/{id}/inscricoes` | `ALUNO` | `HUal-10` |
| `POST` | `/api/palestras/{id}/presenca/pin` | `ALUNO` (inscrito) | `HUal-11` |
| `POST/PATCH` | `/api/palestras/{id}/pin/gerar`, `.../pin/status`, `GET/PATCH .../presencas` | `SECRETARIA` | `HUse-11` |
| `GET` | `/api/palestrante/minhas-palestras` (com total de inscritos) | `PALESTRANTE` | `HUpa03` |
| `POST/GET/DELETE` | `/api/palestras/{id}/materiais` (+ download pelos participantes) | `PALESTRANTE` (da palestra), `ALUNO`/`SECRETARIA` (download) | `HUpa04` |

**Critério de conclusão da etapa:** fluxo completo de palestra validado, incluindo tentativa duplicada de PIN pelo mesmo CPF retornando erro `409 Conflict` e download de slides anexados pelo palestrante.

---

### Etapa 5 — Motor de Documentos Oficiais, Emissão de Certificados em PDF e Central de Notificações

**Objetivo:** construir o motor de templates e geração automática de PDFs (declarações e certificados de cursos e palestras usando a identidade visual da `HUadm-04`) integrado à Central de Notificações ("Sininho") com lembretes manuais e agendados.

**Histórias de Usuário cobertas (10 HUs):**
- **Secretária:** `HUse-05`, `HUse-06`, `HUse-08`, `HUse-10`, `HUse-12`
- **Aluno:** `HUal-06`, `HUal-08`, `HUal-12`
- **Palestrante:** `HUpa05`, `HUpa06`

**Entregas Técnicas:**
1. **Dependência de PDF e Templates:**
   - Adicionar **OpenHTMLToPDF** (ou **OpenPDF** + **Thymeleaf**) para renderizar modelos HTML com placeholders (`{{NOME_ALUNO}}`, `{{CPF}}`, `{{CURSO}}`, `{{CARGA_HORARIA}}`, `{{PERIODO}}`, `{{PALESTRA}}`, `{{DIRETOR}}`, `{{LOGO}}`, `{{CODIGO_VALIDACAO}}`) mesclados aos `parametros_institucionais` da Etapa 1.
2. **Migrations Flyway (`V5__documentos_certificados_e_notificacoes.sql`):**
   - `modelos_documento` (id, nome, tipo `DECLARACAO_CURSO|CERTIFICADO_CURSO|CERTIFICADO_PALESTRA_ALUNO|CERTIFICADO_PALESTRA_PALESTRANTE`, conteudo_html, ativo, criado_por_id, atualizado_em).
   - `solicitacoes_documento` (id, aluno_id, curso_id, turma_id, tipo `DECLARACAO|CERTIFICADO`, status `PENDENTE|APROVADA|RECUSADA`, justificativa_recusa, modelo_id, arquivo_pdf_path, codigo_autenticidade, analisado_por_id, solicitado_em, analisado_em).
   - `certificados_palestra` (id, palestra_id, usuario_id, papel `ALUNO|PALESTRANTE`, modelo_id, arquivo_pdf_path, codigo_autenticidade, emitido_por_id, emitido_em; `UNIQUE(palestra_id, usuario_id, papel)`).
   - `notificacoes` (id, destinatario_id, titulo, mensagem, tipo `PALESTRA|LEMBRETE|DOCUMENTO_APROVADO|DOCUMENTO_RECUSADO|GERAL`, lida `INTEGER 0|1`, anexo_tipo, anexo_referencia_id, criado_por_id, criado_em).
   - `palestras_lembretes_enviados` (controle de idempotência para evitar envio duplicado de lembretes automáticos).
3. **Regras de Negócio Críticas:**
   - **Declarações e Certificados de Cursos (`HUal-06`, `HUse-06`):** ao listar a solicitação para a Secretária, a API já retorna o resumo de frequência e notas do aluno no curso; se aprovada, gera o PDF, persiste o arquivo, grava `audit_logs` e cria notificação vinculada ao PDF; se recusada, exige `justificativaRecusa` não vazia e notifica o aluno.
   - **Certificados de Palestras (`HUse-12`, `HUal-12`, `HUpa06`):** emissão em lote (ou individual) gera PDF exclusivamente para o palestrante vinculado e para alunos com `status_presenca = 'PRESENTE'`, registrando cada emissão em `audit_logs` e disparando notificação para cada contemplado.
   - **Central de Notificações (`HUal-08`, `HUpa05`, `HUse-08`, `HUse-10`):**
     - Sininho retorna contador de não lidas, lista paginada e link/endpoint direto para download quando a notificação referenciar um certificado ou declaração aprovada.
     - Lembretes manuais permitem segmentação (todos os alunos/professores/palestrantes, por curso/turma ou destinatários específicos).
     - Divulgação de palestra (`POST /api/palestras/{id}/divulgar`) notifica alunos ativos; job `@Scheduled` (Spring Scheduler) dispara lembretes automáticos antes do evento (ex.: 24h e 2h antes) para inscritos e palestrante, sem duplicação.

**Principais Endpoints REST:**
| Método | Endpoint | Perfis Permitidos | HUs |
| :--- | :--- | :--- | :--- |
| `CRUD` | `/api/modelos-documento` | `SECRETARIA` | `HUse-05` |
| `POST/GET` | `/api/alunos/me/solicitacoes-documentos`, `.../{id}/download` | `ALUNO` | `HUal-06` |
| `GET/PATCH` | `/api/solicitacoes-documentos`, `.../{id}/aprovar`, `.../{id}/recusar` | `SECRETARIA` | `HUse-06` |
| `POST` | `/api/palestras/{id}/emitir-certificados` | `SECRETARIA` | `HUse-12` |
| `GET` | `/api/me/certificados-palestras`, `.../{id}/download` | `ALUNO`, `PALESTRANTE` | `HUal-12`, `HUpa06` |
| `POST` | `/api/notificacoes/lembretes` e `/api/palestras/{id}/divulgar` | `SECRETARIA` | `HUse-08`, `HUse-10` |
| `GET/PATCH` | `/api/me/notificacoes`, `.../{id}/ler`, `.../ler-todas`, `.../{id}/download-anexo` | Todos autenticados | `HUal-08`, `HUpa05` |

**Critério de conclusão da etapa:** PDFs gerados com cabeçalho/rodapé/logo institucionais e dados preenchidos; alunos `AUSENTE` bloqueados de receber certificado de palestra; download direto pelo sininho funcional e auditoria de todas as emissões gravada.

---

### Etapa 6 — Dashboards, Relatórios Exportáveis, Auditoria Consolidada e Qualidade para Produção

**Objetivo:** consolidar os painéis gerenciais, geração e exportação de relatórios por período, consulta completa da trilha de auditoria, documentação OpenAPI/Swagger, otimização do SQLite e bateria de testes ponta a ponta.

**Histórias de Usuário cobertas (5 HUs + hardening final):**
- **Coordenador:** `HUco-01`, `HUco-11`
- **Secretária:** `HUse-07`
- **Administrador:** `HUadm-06`, `HUadm-07`

**Entregas Técnicas:**
1. **Migrations Flyway (`V6__indices_relatorios_e_auditoria.sql`):**
   - Criação de índices compostos em colunas de data/status (`inscricoes_cursos`, `palestras`, `certificados_palestra`, `solicitacoes_documento`, `audit_logs`) para garantir consultas rápidas em SQLite mesmo com crescimento da base.
2. **Dashboards e Métricas Agregadas:**
   - **Coordenador (`HUco-01`):** total de projetos, cursos ativos/abertos, turmas em andamento, vagas preenchidas e cadastros pendentes de aprovação.
   - **Administrador (`HUadm-07`):** visão macro consolidada por período (total de cursos, palestras, usuários por perfil, alunos certificados em cursos e palestras, taxa média de presença e comparativo mensal).
3. **Relatórios Filtrados por Período e Exportação (`HUco-11`, `HUse-07`, `HUadm-07`):**
   - Tipos suportados: *Inscrições e Matrículas por Curso*, *Ocupação e Desempenho de Turmas*, *Documentos e Certificados Emitidos*, *Participação em Palestras*, *Consolidado Gerencial*.
   - Filtros: `dataInicio`, `dataFim`, `cursoId`, `projetoId`, `unidadeSaudeId`, `status`.
   - Retorno em JSON (para visualização em tela no frontend) e exportação binária em **CSV** e **PDF** (reutilizando o motor de PDF e cabeçalho institucional da Etapa 5).
4. **Painel de Auditoria (`HUadm-06`):**
   - Consulta paginada de `audit_logs` com filtros por tipo de ação (`APROVACAO_CADASTRO`, `RECUSA_CADASTRO`, `VALIDACAO_DOCUMENTO`, `RECUSA_DOCUMENTO`, `EMISSAO_CERTIFICADO_CURSO`, `EMISSAO_CERTIFICADO_PALESTRA`, `ALTERACAO_PERFIL_STATUS`), autor, período e entidade.
5. **Documentação, Testes e Operação SQLite:**
   - Finalizar anotações **OpenAPI 3 / Swagger UI** (`/swagger-ui.html`) com exemplos de payloads, códigos de erro e esquema Bearer JWT para acelerar a integração com o frontend.
   - Suíte completa de testes (`@SpringBootTest` + `MockMvc` usando banco SQLite temporário isolado por perfil `test`) cobrindo os fluxos principais de todos os 6 perfis e matriz de permissões RBAC.
   - Rotina opcional de backup seguro online do SQLite via `VACUUM INTO` (sem corrupção de WAL).

**Principais Endpoints REST:**
| Método | Endpoint | Perfis Permitidos | HUs |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/coordenador/dashboard` | `COORDENADOR` | `HUco-01` |
| `GET` | `/api/admin/dashboard` | `ADMIN` | `HUadm-07` |
| `GET` | `/api/relatorios/{tipo}` e `.../exportar?formato=PDF\|CSV&inicio=...&fim=...` | `COORDENADOR`, `SECRETARIA`, `ADMIN` (escopo por perfil) | `HUco-11`, `HUse-07`, `HUadm-07` |
| `GET` | `/api/admin/auditoria?acao=...&autorId=...&inicio=...&fim=...` | `ADMIN` | `HUadm-06` |

**Critério de conclusão da etapa:** 100% das 53 HUs implementadas e testadas, exportação CSV/PDF validada, Swagger publicado e todos os testes automatizados verdes (`./gradlew test`).

---

## 3. Matriz de Rastreabilidade Completa (53 HUs)

| Etapa | Foco Principal | Histórias de Usuário Cobertas | Qtd. |
| :--- | :--- | :--- | :---: |
| **Etapa 1** | Fundação SQLite 3, JWT/RBAC, Cadastros, Perfis e Parâmetros | `HUadm-01`, `HUadm-02`, `HUadm-03`, `HUadm-04`, `HUadm-05`, `HUal-01`, `HUal-02`, `HUpa01`, `HUpa02`, `HUco-09`, `HUpr-04`, `HUpa07` | **12** |
| **Etapa 2** | Documentos de Identificação, Projetos, Cursos, Inscrições e Turmas | `HUal-03`, `HUal-04`, `HUco-02`, `HUco-03`, `HUco-04`, `HUco-05`, `HUco-06`, `HUco-07`, `HUco-08`, `HUco-10`, `HUse-01`, `HUse-02`, `HUse-03`, `HUse-04` | **14** |
| **Etapa 3** | Sala de Aula: Frequências, Notas e Materiais Didáticos | `HUpr-01`, `HUpr-02`, `HUpr-03`, `HUal-05`, `HUal-07` | **5** |
| **Etapa 4** | Eventos Científicos, Palestras, Slides e Presença via PIN | `HUse-09`, `HUse-11`, `HUal-09`, `HUal-10`, `HUal-11`, `HUpa03`, `HUpa04` | **7** |
| **Etapa 5** | Modelos Oficiais, Certificados/Declarações PDF e Notificações | `HUse-05`, `HUse-06`, `HUse-08`, `HUse-10`, `HUse-12`, `HUal-06`, `HUal-08`, `HUal-12`, `HUpa05`, `HUpa06` | **10** |
| **Etapa 6** | Dashboards, Relatórios Exportáveis, Auditoria e Testes E2E | `HUco-01`, `HUco-11`, `HUse-07`, `HUadm-06`, `HUadm-07` | **5** |
| **Total** | **Cobertura integral dos 6 perfis do documento de requisitos** | **Todas as HUs de Aluno (12), Coordenador (11), Professor (4), Secretária (12), Admin (7) e Palestrante (7)** | **53** |

---

## 4. Pontos de Alinhamento Recomendados Antes de Iniciar o Código

1. **Bloqueio documental na inscrição/matrícula (`HUal-03` × `HUal-04` × `HUse-02`):** o documento de identificação validado deve bloquear já a *solicitação* de inscrição pelo aluno, ou apenas a *aprovação* pela Secretária / *enturmação* pelo Coordenador? (Recomendação: permitir solicitar inscrição com documento enviado e bloquear a aprovação/enturmação até o documento estar `VALIDADO`).
2. **Aprovação de cadastros pela Secretária (`HUal-01` × `HUco-09`):** `HUal-01` cita aprovação por Coordenador ou Secretária, enquanto `HUco-09` concentra Alunos, Professores e Palestrantes no Coordenador. Recomendação adotada no plano: **Coordenador** aprova Alunos, Professores e Palestrantes; **Secretária** pode aprovar cadastros de Alunos.
3. **Auto-cadastro de Professor:** como `HUco-09` prevê aprovação de cadastro de Professores, o endpoint público de registro aceitará `ALUNO`, `PROFESSOR` e `PALESTRANTE`.
4. **Compatibilidade Spring Boot `4.2.0` + SQLite 3:** na Etapa 1, validaremos imediatamente em build/teste a combinação `spring-boot 4.2.0` + `hibernate-community-dialects` + `flyway-core` + `sqlite-jdbc`; caso algum plugin/dialeto ainda apresente incompatibilidade com Spring Boot 4.2, avaliaremos o ajuste de versão (ex.: Spring Boot 3.4/3.5 LTS) logo na configuração inicial.
5. **Notificações externas (e-mail) vs internas:** todas as HUs especificam o "ícone de sininho" (notificações in-app). Caso deseje também disparo por e-mail SMTP para lembretes de palestras (`HUse-08`, `HUse-10`), podemos acoplar um adaptador `JavaMailSender` opcional na Etapa 5.
