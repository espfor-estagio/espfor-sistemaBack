package com.espfor.demo.service;

import com.espfor.demo.dto.documento.ModeloDocumentoRequest;
import com.espfor.demo.dto.documento.ModeloDocumentoResponse;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.ModeloDocumento;
import com.espfor.demo.model.Usuario;
import com.espfor.demo.repository.ModeloDocumentoRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ModeloDocumentoService {

    private final ModeloDocumentoRepository repo;

    @Transactional
    public ModeloDocumentoResponse criar(ModeloDocumentoRequest req, Usuario autor) {
        ModeloDocumento m = ModeloDocumento.builder()
                .nome(req.nome().trim())
                .tipo(req.tipo())
                .conteudoHtml(req.conteudoHtml())
                .ativo(req.ativo() == null || req.ativo())
                .criadoPor(autor)
                .atualizadoEm(LocalDateTime.now().withNano(0))
                .build();
        return ModeloDocumentoResponse.fromEntity(repo.save(m));
    }

    @Transactional
    public ModeloDocumentoResponse atualizar(Long id, ModeloDocumentoRequest req) {
        ModeloDocumento m = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modelo de documento nao encontrado."));
        m.setNome(req.nome().trim());
        m.setTipo(req.tipo());
        m.setConteudoHtml(req.conteudoHtml());
        if (req.ativo() != null) {
            m.setAtivo(req.ativo());
        }
        m.setAtualizadoEm(LocalDateTime.now().withNano(0));
        return ModeloDocumentoResponse.fromEntity(repo.save(m));
    }

    @Transactional(readOnly = true)
    public List<ModeloDocumentoResponse> listar() {
        return repo.findAllByOrderByIdDesc().stream().map(ModeloDocumentoResponse::fromEntity).toList();
    }

    @Transactional
    public void excluir(Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Modelo de documento nao encontrado.");
        }
        repo.deleteById(id);
        repo.flush();
    }
}
