package com.espfor.demo.service;

import com.espfor.demo.dto.curso.CursoRequest;
import com.espfor.demo.dto.curso.CursoResponse;
import com.espfor.demo.dto.curso.PeriodoInscricaoRequest;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.Projeto;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusInscricaoCurso;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.InscricaoCursoRepository;
import com.espfor.demo.repository.ProjetoRepository;
import com.espfor.demo.repository.TurmaRepository;
import com.espfor.demo.security.AuthenticatedUser;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CursoService {

    private final CursoRepository cursoRepository;
    private final ProjetoRepository projetoRepository;
    private final InscricaoCursoRepository inscricaoCursoRepository;
    private final TurmaRepository turmaRepository;

    @Transactional(readOnly = true)
    public List<CursoResponse> listar(
            AuthenticatedUser ator,
            Long projetoId,
            Boolean apenasAtivos,
            Boolean apenasInscricoesAbertas
    ) {
        boolean filtrarAtivos = (ator != null && ator.getPerfil() == PerfilUsuario.ALUNO)
                || Boolean.TRUE.equals(apenasAtivos);

        List<Curso> cursos;
        if (projetoId != null && filtrarAtivos) {
            cursos = cursoRepository.findByProjetoIdAndAtivoTrueOrderByNomeAsc(projetoId);
        } else if (projetoId != null) {
            cursos = cursoRepository.findByProjetoIdOrderByNomeAsc(projetoId);
        } else if (filtrarAtivos) {
            cursos = cursoRepository.findByAtivoTrueOrderByNomeAsc();
        } else {
            cursos = cursoRepository.findAllByOrderByNomeAsc();
        }

        if (Boolean.TRUE.equals(apenasInscricoesAbertas)) {
            LocalDate hoje = LocalDate.now();
            cursos = cursos.stream().filter(c -> c.isInscricoesAbertasEm(hoje)).toList();
        }

        if (cursos.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> ocupadasPorCurso = mapearVagasOcupadas(cursos);
        return cursos.stream()
                .map(c -> CursoResponse.fromEntity(c, ocupadasPorCurso.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CursoResponse buscarPorId(Long id) {
        Curso curso = cursoRepository.findWithProjetoById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));
        long ocupadas = inscricaoCursoRepository.countByCursoIdAndStatus(id, StatusInscricaoCurso.APROVADA);
        return CursoResponse.fromEntity(curso, ocupadas);
    }

    @Transactional
    public CursoResponse criar(CursoRequest request) {
        validarDatasCurso(request.dataInicio(), request.dataFim());
        validarPeriodoInscricaoOpcional(request.inscricaoInicio(), request.inscricaoFim());

        Projeto projeto = buscarProjetoSeInformado(request.projetoId());

        Curso curso = Curso.builder()
                .projeto(projeto)
                .nome(request.nome().trim())
                .cargaHoraria(request.cargaHoraria())
                .quantidadeVagas(request.quantidadeVagas())
                .descricaoCatalogo(trimOrNull(request.descricaoCatalogo()))
                .dataInicio(request.dataInicio())
                .dataFim(request.dataFim())
                .diasHorarios(trimOrNull(request.diasHorarios()))
                .inscricaoInicio(request.inscricaoInicio())
                .inscricaoFim(request.inscricaoFim())
                .ativo(request.ativo() != null ? request.ativo() : true)
                .build();

        Curso salvo = cursoRepository.save(curso);
        return CursoResponse.fromEntity(salvo, 0L);
    }

    @Transactional
    public CursoResponse atualizar(Long id, CursoRequest request) {
        validarDatasCurso(request.dataInicio(), request.dataFim());
        validarPeriodoInscricaoOpcional(request.inscricaoInicio(), request.inscricaoFim());

        Curso curso = cursoRepository.findWithProjetoById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));
        long aprovadas = inscricaoCursoRepository.countByCursoIdAndStatus(id, StatusInscricaoCurso.APROVADA);
        if (request.quantidadeVagas() < aprovadas) {
            throw new BusinessException(
                    "A quantidade de vagas nao pode ser inferior ao total de inscricoes ja aprovadas (" + aprovadas + ")."
            );
        }

        curso.setProjeto(buscarProjetoSeInformado(request.projetoId()));
        curso.setNome(request.nome().trim());
        curso.setCargaHoraria(request.cargaHoraria());
        curso.setQuantidadeVagas(request.quantidadeVagas());
        curso.setDescricaoCatalogo(trimOrNull(request.descricaoCatalogo()));
        curso.setDataInicio(request.dataInicio());
        curso.setDataFim(request.dataFim());
        curso.setDiasHorarios(trimOrNull(request.diasHorarios()));
        curso.setInscricaoInicio(request.inscricaoInicio());
        curso.setInscricaoFim(request.inscricaoFim());
        if (request.ativo() != null) {
            curso.setAtivo(request.ativo());
        }

        Curso salvo = cursoRepository.save(curso);
        return CursoResponse.fromEntity(salvo, aprovadas);
    }

    @Transactional
    public CursoResponse atualizarPeriodoInscricao(Long id, PeriodoInscricaoRequest request) {
        if (request.inscricaoFim().isBefore(request.inscricaoInicio())) {
            throw new BusinessException("A data final de inscricao nao pode ser anterior a data inicial.");
        }
        Curso curso = cursoRepository.findWithProjetoById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));

        curso.setInscricaoInicio(request.inscricaoInicio());
        curso.setInscricaoFim(request.inscricaoFim());
        if (request.ativo() != null) {
            curso.setAtivo(request.ativo());
        }
        Curso salvo = cursoRepository.save(curso);
        long aprovadas = inscricaoCursoRepository.countByCursoIdAndStatus(id, StatusInscricaoCurso.APROVADA);
        return CursoResponse.fromEntity(salvo, aprovadas);
    }

    @Transactional
    public CursoResponse alterarStatus(Long id, boolean ativo) {
        Curso curso = cursoRepository.findWithProjetoById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));
        curso.setAtivo(ativo);
        Curso salvo = cursoRepository.save(curso);
        long aprovadas = inscricaoCursoRepository.countByCursoIdAndStatus(id, StatusInscricaoCurso.APROVADA);
        return CursoResponse.fromEntity(salvo, aprovadas);
    }

    @Transactional
    public void excluir(Long id) {
        if (!cursoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Curso nao encontrado.");
        }
        if (inscricaoCursoRepository.existsByCursoId(id) || turmaRepository.existsByCursoId(id)) {
            throw new ConflictException("Nao e possivel excluir curso que possui inscricoes ou turmas vinculadas.");
        }
        cursoRepository.deleteById(id);
        cursoRepository.flush();
    }

    private Projeto buscarProjetoSeInformado(Long projetoId) {
        if (projetoId == null) {
            return null;
        }
        return projetoRepository.findById(projetoId)
                .orElseThrow(() -> new ResourceNotFoundException("Projeto informado nao encontrado."));
    }

    private void validarDatasCurso(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new BusinessException("A data final do curso nao pode ser anterior a data inicial.");
        }
    }

    private void validarPeriodoInscricaoOpcional(LocalDate inicio, LocalDate fim) {
        if ((inicio != null && fim == null) || (inicio == null && fim != null)) {
            throw new BusinessException("Informe tanto a data inicial quanto a data final do periodo de inscricao.");
        }
        if (inicio != null && fim.isBefore(inicio)) {
            throw new BusinessException("A data final de inscricao nao pode ser anterior a data inicial.");
        }
    }

    private Map<Long, Long> mapearVagasOcupadas(List<Curso> cursos) {
        List<Long> ids = cursos.stream().map(Curso::getId).toList();
        Map<Long, Long> mapa = new HashMap<>();
        for (Object[] row : inscricaoCursoRepository.countByCursoIdsAndStatus(ids, StatusInscricaoCurso.APROVADA)) {
            mapa.put((Long) row[0], (Long) row[1]);
        }
        return mapa;
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
