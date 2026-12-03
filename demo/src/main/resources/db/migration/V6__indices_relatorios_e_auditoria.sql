-- Etapa 6: Indices compostos para dashboards, relatorios por periodo e auditoria consolidada

CREATE INDEX idx_inscricoes_cursos_status_criado ON inscricoes_cursos (status, criado_em);
CREATE INDEX idx_inscricoes_cursos_criado ON inscricoes_cursos (criado_em);

CREATE INDEX idx_turmas_periodo ON turmas (data_inicio, data_fim);
CREATE INDEX idx_matriculas_turmas_data ON matriculas_turmas (matriculado_em);
CREATE INDEX idx_frequencias_data_presente ON frequencias (data_aula, presente);

CREATE INDEX idx_palestras_data_status ON palestras (data_evento, status);
CREATE INDEX idx_inscricoes_palestras_unidade ON inscricoes_palestras (unidade_saude_id, status_presenca);

CREATE INDEX idx_certificados_palestra_emitido ON certificados_palestra (emitido_em, papel);
CREATE INDEX idx_certificados_palestra_palestra ON certificados_palestra (palestra_id, papel);

CREATE INDEX idx_solicitacoes_doc_status_data ON solicitacoes_documento (status, solicitado_em);
CREATE INDEX idx_solicitacoes_doc_curso_tipo ON solicitacoes_documento (curso_id, tipo, status);

CREATE INDEX idx_audit_logs_criado_em ON audit_logs (criado_em);
CREATE INDEX idx_audit_logs_entidade_data ON audit_logs (entidade, criado_em);
CREATE INDEX idx_audit_logs_autor_data ON audit_logs (autor_id, criado_em);
