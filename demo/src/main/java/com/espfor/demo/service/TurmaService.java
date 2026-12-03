package com.espfor.demo.service;

import com.espfor.demo.dto.turma.AlunoDisponivelTurmaResponse;
import com.espfor.demo.dto.turma.MatriculaTurmaResponse;
import com.espfor.demo.dto.turma.TurmaRequest;
import com.espfor.demo.dto.turma.TurmaResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.InscricaoCurso;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.TipoAvaliacao;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusDocumento;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import com.espfor.demo.model.enums.StatusUsuario;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.DocumentoIdentificacaoRepository;
import com.espfor.demo.repository.InscricaoCursoRepository;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.TipoAvaliacaoRepository;
import com.espfor.demo.repository.TurmaRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final CursoRepository cursoRepository;
    private final UsuarioRepository usuarioRepository;
    private final TipoAvaliacaoRepository tipoAvaliacaoRepository;
    private final InscricaoCursoRepository inscricaoCursoRepository;
    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final DocumentoIdentificacaoRepository documentoRepository;

    @Transactional(readOnly = true)
    public List<TurmaResponse> listar(Long cursoId) {
        List<Turma> turmas;
        if (cursoId != null) {
            if (!cursoRepository.existsById(cursoId)) {
                throw new ResourceNotFoundException("Curso nao encontrado.");
            }
            turmas = turmaRepository.findByCursoIdOrderByDataInicioAscNomeAsc(cursoId);
        } else {
            turmas = turmaRepository.findAllByOrderByDataInicioDescNomeAsc();
        }
        return turmas.stream().map(this::montarResponseComAlunos).toList();
    }

    @Transactional(readOnly = true)
    public TurmaResponse buscarPorId(Long id) {
        Turma turma = turmaRepository.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));
        return montarResponseComAlunos(turma);
    }

    @Transactional(readOnly = true)
    public List<MatriculaTurmaResponse> listarAlunosDaTurma(Long turmaId) {
        if (!turmaRepository.existsById(turmaId)) {
            throw new ResourceNotFoundException("Turma nao encontrada.");
        }
        return matriculaTurmaRepository.findByTurmaIdOrderByMatriculadoEmAsc(turmaId)
                .stream()
                .map(MatriculaTurmaResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlunoDisponivelTurmaResponse> listarAlunosAprovadosDisponiveis(Long cursoId) {
        if (!cursoRepository.existsById(cursoId)) {
            throw new ResourceNotFoundException("Curso nao encontrado.");
        }
        return inscricaoCursoRepository.findAprovadasDisponiveisParaEnturmacao(cursoId, StatusInscricaoCurso.APROVADA)
                .stream()
                .map(AlunoDisponivelTurmaResponse::fromInscricao)
                .toList();
    }

    @Transactional
    public TurmaResponse criar(Long cursoId, TurmaRequest request) {
        validarDatas(request.dataInicio(), request.dataFim());

        Curso curso = cursoRepository.findById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));
        Usuario professor = buscarProfessorSeInformado(request.professorId());
        TipoAvaliacao tipoAvaliacao = buscarTipoAvaliacaoSeInformado(request.tipoAvaliacaoId());

        Turma turma = Turma.builder()
                .curso(curso)
                .professor(professor)
                .tipoAvaliacao(tipoAvaliacao)
                .nome(request.nome().trim())
                .diasSemana(request.diasSemana().trim())
                .horarios(request.horarios().trim())
                .salaAmbiente(trimOrNull(request.salaAmbiente()))
                .dataInicio(request.dataInicio())
                .dataFim(request.dataFim())
                .limiteVagas(request.limiteVagas())
                .build();

        Turma salva = turmaRepository.save(turma);

        List<InscricaoCurso> inscricoesParaAlocar = resolverInscricoesIniciais(cursoId, request);
        List<MatriculaTurma> novasMatriculas = new ArrayList<>();
        for (InscricaoCurso inscricao : inscricoesParaAlocar) {
            novasMatriculas.add(MatriculaTurma.builder()
                    .turma(salva)
                    .aluno(inscricao.getAluno())
                    .inscricao(inscricao)
                    .build());
        }
        if (!novasMatriculas.isEmpty()) {
            matriculaTurmaRepository.saveAll(novasMatriculas);
            matriculaTurmaRepository.flush();
        }

        return buscarPorId(salva.getId());
    }

    @Transactional
    public TurmaResponse atualizar(Long id, TurmaRequest request) {
        validarDatas(request.dataInicio(), request.dataFim());

        Turma turma = turmaRepository.findWithDetalhesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));

        long matriculados = matriculaTurmaRepository.countByTurmaId(id);
        if (request.limiteVagas() < matriculados) {
            throw new BusinessException(
                    "O limite de vagas nao pode ser inferior ao total de alunos ja matriculados (" + matriculados + ")."
            );
        }

        turma.setProfessor(buscarProfessorSeInformado(request.professorId()));
        turma.setTipoAvaliacao(buscarTipoAvaliacaoSeInformado(request.tipoAvaliacaoId()));
        turma.setNome(request.nome().trim());
        turma.setDiasSemana(request.diasSemana().trim());
        turma.setHorarios(request.horarios().trim());
        turma.setSalaAmbiente(trimOrNull(request.salaAmbiente()));
        turma.setDataInicio(request.dataInicio());
        turma.setDataFim(request.dataFim());
        turma.setLimiteVagas(request.limiteVagas());

        turmaRepository.save(turma);
        return buscarPorId(id);
    }

    @Transactional
    public void excluir(Long id) {
        if (!turmaRepository.existsById(id)) {
            throw new ResourceNotFoundException("Turma nao encontrada.");
        }
        if (matriculaTurmaRepository.countByTurmaId(id) > 0) {
            throw new ConflictException("Nao e possivel excluir turma que possui alunos matriculados.");
        }
        turmaRepository.deleteById(id);
        turmaRepository.flush();
    }

    @Transactional
    public MatriculaTurmaResponse adicionarAluno(Long turmaId, Long alunoId) {
        Turma turma = turmaRepository.findWithDetalhesById(turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));
        Usuario aluno = usuarioRepository.findById(alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aluno nao encontrado."));

        Long cursoId = turma.getCurso().getId();
        InscricaoCurso inscricao = inscricaoCursoRepository.findWithDetalhesByCursoIdAndAlunoId(cursoId, alunoId)
                .orElseThrow(() -> new BusinessException("O aluno nao possui inscricao aprovada neste curso."));

        if (inscricao.getStatus() != StatusInscricaoCurso.APROVADA) {
            throw new BusinessException("A inscricao do aluno neste curso nao esta APROVADA (status atual: " + inscricao.getStatus() + ").");
        }
        if (!documentoRepository.existsByAlunoIdAndStatus(alunoId, StatusDocumento.VALIDADO)) {
            throw new BusinessException("O aluno nao possui documento de identificacao validado.");
        }
        if (matriculaTurmaRepository.existsByTurmaIdAndAlunoId(turmaId, alunoId)) {
            throw new ConflictException("Aluno ja esta matriculado nesta turma.");
        }
        if (matriculaTurmaRepository.existsByTurmaCursoIdAndAlunoId(cursoId, alunoId)) {
            throw new ConflictException("Aluno ja esta matriculado em outra turma deste curso.");
        }

        long matriculados = matriculaTurmaRepository.countByTurmaId(turmaId);
        if (matriculados >= turma.getLimiteVagas()) {
            throw new BusinessException("A turma atingiu o limite maximo de vagas (" + turma.getLimiteVagas() + ").");
        }

        MatriculaTurma matricula = MatriculaTurma.builder()
                .turma(turma)
                .aluno(aluno)
                .inscricao(inscricao)
                .build();
        MatriculaTurma salva = matriculaTurmaRepository.save(matricula);
        return MatriculaTurmaResponse.fromEntity(salva);
    }

    @Transactional
    public void removerAluno(Long turmaId, Long alunoId) {
        if (!turmaRepository.existsById(turmaId)) {
            throw new ResourceNotFoundException("Turma nao encontrada.");
        }
        MatriculaTurma matricula = matriculaTurmaRepository.findByTurmaIdAndAlunoId(turmaId, alunoId)
                .orElseThrow(() -> new ResourceNotFoundException("Matricula do aluno nesta turma nao encontrada."));
        matriculaTurmaRepository.delete(matricula);
        matriculaTurmaRepository.flush();
    }

    private List<InscricaoCurso> resolverInscricoesIniciais(Long cursoId, TurmaRequest request) {
        List<InscricaoCurso> disponiveis = inscricaoCursoRepository
                .findAprovadasDisponiveisParaEnturmacao(cursoId, StatusInscricaoCurso.APROVADA);

        // Quando alunoIds nao e informado (null), puxa automaticamente candidatos aprovados ate o limite de vagas (HUco-06).
        if (request.alunoIds() == null) {
            return disponiveis.stream()
                    .limit(request.limiteVagas())
                    .toList();
        }

        Set<Long> solicitados = new LinkedHashSet<>(request.alunoIds());
        if (solicitados.isEmpty()) {
            return List.of();
        }
        if (solicitados.size() > request.limiteVagas()) {
            throw new BusinessException(
                    "Quantidade de alunos selecionados (" + solicitados.size() + ") excede o limite de vagas da turma (" + request.limiteVagas() + ")."
            );
        }

        Map<Long, InscricaoCurso> disponiveisPorAluno = disponiveis.stream()
                .collect(Collectors.toMap(i -> i.getAluno().getId(), Function.identity()));

        List<InscricaoCurso> selecionados = new ArrayList<>();
        for (Long alunoId : solicitados) {
            InscricaoCurso inscricao = disponiveisPorAluno.get(alunoId);
            if (inscricao == null) {
                throw new BusinessException(
                        "Aluno ID " + alunoId + " nao possui inscricao aprovada disponivel para enturmacao neste curso."
                );
            }
            selecionados.add(inscricao);
        }
        return selecionados;
    }

    private TurmaResponse montarResponseComAlunos(Turma turma) {
        List<MatriculaTurmaResponse> alunos = matriculaTurmaRepository
                .findByTurmaIdOrderByMatriculadoEmAsc(turma.getId())
                .stream()
                .map(MatriculaTurmaResponse::fromEntity)
                .toList();
        return TurmaResponse.fromEntity(turma, alunos);
    }

    private Usuario buscarProfessorSeInformado(Long professorId) {
        if (professorId == null) {
            return null;
        }
        Usuario professor = usuarioRepository.findById(professorId)
                .orElseThrow(() -> new ResourceNotFoundException("Professor informado nao encontrado."));
        if (professor.getPerfil() != PerfilUsuario.PROFESSOR) {
            throw new BusinessException("O usuario informado nao possui perfil PROFESSOR.");
        }
        if (professor.getStatus() != StatusUsuario.ATIVO) {
            throw new BusinessException("O professor informado nao esta ATIVO.");
        }
        return professor;
    }

    private TipoAvaliacao buscarTipoAvaliacaoSeInformado(Long tipoAvaliacaoId) {
        if (tipoAvaliacaoId == null) {
            return null;
        }
        TipoAvaliacao tipo = tipoAvaliacaoRepository.findById(tipoAvaliacaoId)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de avaliacao informado nao encontrado."));
        if (!Boolean.TRUE.equals(tipo.getAtivo())) {
            throw new BusinessException("O tipo de avaliacao informado esta inativo.");
        }
        return tipo;
    }

    private void validarDatas(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new BusinessException("A data final da turma nao pode ser anterior a data inicial.");
        }
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
