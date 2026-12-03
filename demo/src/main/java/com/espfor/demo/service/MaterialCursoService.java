package com.espfor.demo.service;

import com.espfor.demo.dto.academico.MaterialCursoResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ForbiddenOperationException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.MaterialCurso;
import com.espfor.demo.model.MatriculaTurma;
import com.espfor.demo.model.Turma;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.MaterialCursoRepository;
import com.espfor.demo.repository.MatriculaTurmaRepository;
import com.espfor.demo.repository.TurmaRepository;
import com.espfor.demo.repository.UsuarioRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class MaterialCursoService {

    private static final long MAX_MATERIAL_BYTES = 10L * 1024 * 1024;

    private final TurmaRepository turmaRepository;
    private final MatriculaTurmaRepository matriculaTurmaRepository;
    private final MaterialCursoRepository materialCursoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;

    public record ArquivoMaterial(Resource resource, String contentType, String nomeOriginal) {
    }

    @Transactional(readOnly = true)
    public List<MaterialCursoResponse> listarPorTurmaParaProfessor(Long professorId, Long turmaId) {
        validarTurmaDoProfessor(professorId, turmaId);
        return materialCursoRepository.findByTurmaIdOrderByCriadoEmDesc(turmaId)
                .stream()
                .map(m -> MaterialCursoResponse.fromEntity(m, professorDownloadUrl(turmaId, m.getId())))
                .toList();
    }

    @Transactional
    public MaterialCursoResponse anexarMaterial(
            Long professorId,
            Long turmaId,
            String titulo,
            String descricao,
            MultipartFile arquivo
    ) {
        Turma turma = validarTurmaDoProfessor(professorId, turmaId);
        if (titulo == null || titulo.trim().isEmpty()) {
            throw new BusinessException("Titulo do material didatico e obrigatorio.");
        }
        String tituloLimpo = titulo.trim();
        if (tituloLimpo.length() > 200) {
            throw new BusinessException("Titulo do material deve ter no maximo 200 caracteres.");
        }

        Usuario professor = usuarioRepository.findById(professorId)
                .orElseThrow(() -> new ResourceNotFoundException("Professor nao encontrado."));

        String subdiretorio = "materiais/curso-" + turma.getCurso().getId() + "/turma-" + turma.getId();
        String caminhoRelativo = fileStorageService.store(
                arquivo,
                subdiretorio,
                FileStorageService.MATERIAL_EXTENSIONS,
                FileStorageService.MATERIAL_CONTENT_TYPES,
                MAX_MATERIAL_BYTES
        );

        String nomeOriginal = StringUtils.cleanPath(
                arquivo.getOriginalFilename() != null && !arquivo.getOriginalFilename().isBlank()
                        ? arquivo.getOriginalFilename()
                        : "material"
        );
        String contentType = arquivo.getContentType() != null && !arquivo.getContentType().isBlank()
                ? arquivo.getContentType()
                : fileStorageService.detectContentType(caminhoRelativo);

        MaterialCurso material = MaterialCurso.builder()
                .curso(turma.getCurso())
                .turma(turma)
                .titulo(tituloLimpo)
                .descricao(trimOrNull(descricao))
                .arquivoPath(caminhoRelativo)
                .nomeOriginal(nomeOriginal)
                .contentType(contentType)
                .tamanhoBytes(arquivo.getSize())
                .enviadoPor(professor)
                .build();

        MaterialCurso salvo = materialCursoRepository.save(material);
        return MaterialCursoResponse.fromEntity(salvo, professorDownloadUrl(turmaId, salvo.getId()));
    }

    @Transactional(readOnly = true)
    public ArquivoMaterial carregarArquivoParaProfessor(Long professorId, Long turmaId, Long materialId) {
        validarTurmaDoProfessor(professorId, turmaId);
        MaterialCurso material = materialCursoRepository.findWithDetalhesByIdAndTurmaId(materialId, turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Material didatico nao encontrado nesta turma."));
        return carregarArquivo(material);
    }

    @Transactional
    public void excluirMaterial(Long professorId, Long turmaId, Long materialId) {
        validarTurmaDoProfessor(professorId, turmaId);
        MaterialCurso material = materialCursoRepository.findWithDetalhesByIdAndTurmaId(materialId, turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Material didatico nao encontrado nesta turma."));
        String arquivoPath = material.getArquivoPath();
        materialCursoRepository.delete(material);
        materialCursoRepository.flush();
        fileStorageService.deleteQuietly(arquivoPath);
    }

    @Transactional(readOnly = true)
    public List<MaterialCursoResponse> listarPorTurmaParaAluno(Long alunoId, Long turmaId) {
        validarAlunoMatriculadoNaTurma(alunoId, turmaId);
        return materialCursoRepository.findByTurmaIdOrderByCriadoEmDesc(turmaId)
                .stream()
                .map(m -> MaterialCursoResponse.fromEntity(m, alunoDownloadUrl(turmaId, m.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialCursoResponse> listarTodosMateriaisDoAluno(Long alunoId) {
        List<Long> turmaIds = matriculaTurmaRepository.findByAlunoIdOrderByMatriculadoEmDesc(alunoId)
                .stream()
                .map(MatriculaTurma::getTurma)
                .map(Turma::getId)
                .distinct()
                .toList();
        if (turmaIds.isEmpty()) {
            return List.of();
        }
        return materialCursoRepository.findByTurmaIdInOrderByCriadoEmDesc(turmaIds)
                .stream()
                .map(m -> MaterialCursoResponse.fromEntity(m, alunoDownloadUrl(m.getTurma().getId(), m.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ArquivoMaterial carregarArquivoParaAluno(Long alunoId, Long turmaId, Long materialId) {
        validarAlunoMatriculadoNaTurma(alunoId, turmaId);
        MaterialCurso material = materialCursoRepository.findWithDetalhesByIdAndTurmaId(materialId, turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Material didatico nao encontrado nesta turma."));
        return carregarArquivo(material);
    }

    private Turma validarTurmaDoProfessor(Long professorId, Long turmaId) {
        Turma turma = turmaRepository.findWithDetalhesById(turmaId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma nao encontrada."));
        if (turma.getProfessor() == null || !turma.getProfessor().getId().equals(professorId)) {
            throw new ForbiddenOperationException("Voce nao esta vinculado como professor desta turma.");
        }
        return turma;
    }

    private void validarAlunoMatriculadoNaTurma(Long alunoId, Long turmaId) {
        if (!turmaRepository.existsById(turmaId)) {
            throw new ResourceNotFoundException("Turma nao encontrada.");
        }
        if (!matriculaTurmaRepository.existsByTurmaIdAndAlunoId(turmaId, alunoId)) {
            throw new ForbiddenOperationException("Acesso negado: voce nao esta matriculado nesta turma.");
        }
    }

    private ArquivoMaterial carregarArquivo(MaterialCurso material) {
        Resource resource = fileStorageService.loadAsResource(material.getArquivoPath());
        String contentType = material.getContentType() != null && !material.getContentType().isBlank()
                ? material.getContentType()
                : fileStorageService.detectContentType(material.getArquivoPath());
        return new ArquivoMaterial(resource, contentType, material.getNomeOriginal());
    }

    private String professorDownloadUrl(Long turmaId, Long materialId) {
        return "/api/professor/turmas/" + turmaId + "/materiais/" + materialId + "/download";
    }

    private String alunoDownloadUrl(Long turmaId, Long materialId) {
        return "/api/alunos/me/turmas/" + turmaId + "/materiais/" + materialId + "/download";
    }

    private String trimOrNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
