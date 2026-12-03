package com.espfor.demo.service;

import com.espfor.demo.dto.projeto.ProjetoRequest;
import com.espfor.demo.dto.projeto.ProjetoResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.Curso;
import com.espfor.demo.model.Projeto;
import com.espfor.demo.repository.CursoRepository;
import com.espfor.demo.repository.ProjetoRepository;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjetoService {

    private final ProjetoRepository projetoRepository;
    private final CursoRepository cursoRepository;

    @Transactional(readOnly = true)
    public List<ProjetoResponse> listar() {
        return projetoRepository.findAllByOrderByDataInicioDescNomeAsc()
                .stream()
                .map(ProjetoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjetoResponse buscarPorId(Long id) {
        Projeto projeto = projetoRepository.findWithCursosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Projeto nao encontrado."));
        return ProjetoResponse.fromEntity(projeto);
    }

    @Transactional
    public ProjetoResponse criar(ProjetoRequest request) {
        validarPeriodo(request.dataInicio(), request.dataFim());

        Projeto projeto = Projeto.builder()
                .nome(request.nome().trim())
                .responsavel(request.responsavel().trim())
                .descricao(trimOrNull(request.descricao()))
                .dataInicio(request.dataInicio())
                .dataFim(request.dataFim())
                .build();

        Projeto salvo = projetoRepository.save(projeto);
        if (request.cursoIds() != null && !request.cursoIds().isEmpty()) {
            sincronizarCursos(salvo, request.cursoIds());
        }
        return buscarPorId(salvo.getId());
    }

    @Transactional
    public ProjetoResponse atualizar(Long id, ProjetoRequest request) {
        validarPeriodo(request.dataInicio(), request.dataFim());

        Projeto projeto = projetoRepository.findWithCursosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Projeto nao encontrado."));

        projeto.setNome(request.nome().trim());
        projeto.setResponsavel(request.responsavel().trim());
        projeto.setDescricao(trimOrNull(request.descricao()));
        projeto.setDataInicio(request.dataInicio());
        projeto.setDataFim(request.dataFim());

        projetoRepository.save(projeto);
        if (request.cursoIds() != null) {
            sincronizarCursos(projeto, request.cursoIds());
        }
        return buscarPorId(projeto.getId());
    }

    @Transactional
    public void excluir(Long id) {
        Projeto projeto = projetoRepository.findWithCursosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Projeto nao encontrado."));
        List<Curso> vinculados = cursoRepository.findByProjetoId(id);
        for (Curso curso : vinculados) {
            curso.setProjeto(null);
        }
        cursoRepository.saveAll(vinculados);
        cursoRepository.flush();
        projetoRepository.delete(projeto);
    }

    @Transactional
    public ProjetoResponse vincularCurso(Long projetoId, Long cursoId) {
        Projeto projeto = projetoRepository.findById(projetoId)
                .orElseThrow(() -> new ResourceNotFoundException("Projeto nao encontrado."));
        Curso curso = cursoRepository.findById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));

        curso.setProjeto(projeto);
        cursoRepository.save(curso);
        cursoRepository.flush();
        return buscarPorId(projetoId);
    }

    @Transactional
    public void desvincularCurso(Long projetoId, Long cursoId) {
        if (!projetoRepository.existsById(projetoId)) {
            throw new ResourceNotFoundException("Projeto nao encontrado.");
        }
        Curso curso = cursoRepository.findWithProjetoById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso nao encontrado."));

        if (curso.getProjeto() == null || !curso.getProjeto().getId().equals(projetoId)) {
            throw new BusinessException("O curso informado nao esta vinculado a este projeto.");
        }
        curso.setProjeto(null);
        cursoRepository.save(curso);
    }

    private void sincronizarCursos(Projeto projeto, List<Long> cursoIds) {
        Set<Long> desejados = new HashSet<>(cursoIds);
        List<Curso> atuais = cursoRepository.findByProjetoId(projeto.getId());
        for (Curso atual : atuais) {
            if (!desejados.contains(atual.getId())) {
                atual.setProjeto(null);
            }
        }

        if (!desejados.isEmpty()) {
            List<Curso> cursosParaVincular = cursoRepository.findAllById(desejados);
            if (cursosParaVincular.size() != desejados.size()) {
                throw new ResourceNotFoundException("Um ou mais cursos informados nao foram encontrados.");
            }
            for (Curso curso : cursosParaVincular) {
                curso.setProjeto(projeto);
            }
            cursoRepository.saveAll(cursosParaVincular);
        }
        cursoRepository.saveAll(atuais);
        cursoRepository.flush();
    }

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new BusinessException("A data final do projeto nao pode ser anterior a data inicial.");
        }
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
