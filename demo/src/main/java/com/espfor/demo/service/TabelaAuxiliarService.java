package com.espfor.demo.service;

import com.espfor.demo.dto.auxiliar.CategoriaProfissionalRequest;
import com.espfor.demo.dto.auxiliar.CategoriaProfissionalResponse;
import com.espfor.demo.dto.auxiliar.TipoAvaliacaoRequest;
import com.espfor.demo.dto.auxiliar.TipoAvaliacaoResponse;
import com.espfor.demo.dto.auxiliar.UnidadeSaudeRequest;
import com.espfor.demo.dto.auxiliar.UnidadeSaudeResponse;
import com.espfor.demo.exception.BusinessException;
import com.espfor.demo.exception.ConflictException;
import com.espfor.demo.exception.ResourceNotFoundException;
import com.espfor.demo.model.CategoriaProfissional;
import com.espfor.demo.model.TipoAvaliacao;
import com.espfor.demo.model.UnidadeSaude;
import com.espfor.demo.model.enums.EscalaTipo;
import com.espfor.demo.repository.CategoriaProfissionalRepository;
import com.espfor.demo.repository.TipoAvaliacaoRepository;
import com.espfor.demo.repository.UnidadeSaudeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TabelaAuxiliarService {

    private final UnidadeSaudeRepository unidadeSaudeRepository;
    private final CategoriaProfissionalRepository categoriaProfissionalRepository;
    private final TipoAvaliacaoRepository tipoAvaliacaoRepository;

    // --- Unidades de Saude / Setores ---

    @Transactional(readOnly = true)
    public List<UnidadeSaudeResponse> listarUnidadesSaude(boolean incluirInativos) {
        List<UnidadeSaude> lista = incluirInativos
                ? unidadeSaudeRepository.findAllByOrderByNomeAsc()
                : unidadeSaudeRepository.findAllByAtivoTrueOrderByNomeAsc();
        return lista.stream().map(UnidadeSaudeResponse::fromEntity).toList();
    }

    @Transactional
    public UnidadeSaudeResponse criarUnidadeSaude(UnidadeSaudeRequest request) {
        String nome = request.nome().trim();
        if (unidadeSaudeRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflictException("Ja existe uma unidade de saude cadastrada com este nome.");
        }
        UnidadeSaude entity = UnidadeSaude.builder()
                .nome(nome)
                .sigla(trimOrNull(request.sigla()))
                .endereco(trimOrNull(request.endereco()))
                .ativo(request.ativo() != null ? request.ativo() : true)
                .build();
        return UnidadeSaudeResponse.fromEntity(unidadeSaudeRepository.save(entity));
    }

    @Transactional
    public UnidadeSaudeResponse atualizarUnidadeSaude(Long id, UnidadeSaudeRequest request) {
        UnidadeSaude entity = unidadeSaudeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade de saude nao encontrada."));
        String nome = request.nome().trim();
        if (unidadeSaudeRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ConflictException("Ja existe outra unidade de saude cadastrada com este nome.");
        }
        entity.setNome(nome);
        entity.setSigla(trimOrNull(request.sigla()));
        entity.setEndereco(trimOrNull(request.endereco()));
        if (request.ativo() != null) {
            entity.setAtivo(request.ativo());
        }
        return UnidadeSaudeResponse.fromEntity(unidadeSaudeRepository.save(entity));
    }

    @Transactional
    public UnidadeSaudeResponse alterarStatusUnidadeSaude(Long id, boolean ativo) {
        UnidadeSaude entity = unidadeSaudeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Unidade de saude nao encontrada."));
        entity.setAtivo(ativo);
        return UnidadeSaudeResponse.fromEntity(unidadeSaudeRepository.save(entity));
    }

    @Transactional
    public void excluirUnidadeSaude(Long id) {
        if (!unidadeSaudeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Unidade de saude nao encontrada.");
        }
        unidadeSaudeRepository.deleteById(id);
        unidadeSaudeRepository.flush();
    }

    // --- Categorias Profissionais ---

    @Transactional(readOnly = true)
    public List<CategoriaProfissionalResponse> listarCategoriasProfissionais(boolean incluirInativos) {
        List<CategoriaProfissional> lista = incluirInativos
                ? categoriaProfissionalRepository.findAllByOrderByNomeAsc()
                : categoriaProfissionalRepository.findAllByAtivoTrueOrderByNomeAsc();
        return lista.stream().map(CategoriaProfissionalResponse::fromEntity).toList();
    }

    @Transactional
    public CategoriaProfissionalResponse criarCategoriaProfissional(CategoriaProfissionalRequest request) {
        String nome = request.nome().trim();
        if (categoriaProfissionalRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflictException("Ja existe uma categoria profissional cadastrada com este nome.");
        }
        CategoriaProfissional entity = CategoriaProfissional.builder()
                .nome(nome)
                .descricao(trimOrNull(request.descricao()))
                .ativo(request.ativo() != null ? request.ativo() : true)
                .build();
        return CategoriaProfissionalResponse.fromEntity(categoriaProfissionalRepository.save(entity));
    }

    @Transactional
    public CategoriaProfissionalResponse atualizarCategoriaProfissional(Long id, CategoriaProfissionalRequest request) {
        CategoriaProfissional entity = categoriaProfissionalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria profissional nao encontrada."));
        String nome = request.nome().trim();
        if (categoriaProfissionalRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ConflictException("Ja existe outra categoria profissional cadastrada com este nome.");
        }
        entity.setNome(nome);
        entity.setDescricao(trimOrNull(request.descricao()));
        if (request.ativo() != null) {
            entity.setAtivo(request.ativo());
        }
        return CategoriaProfissionalResponse.fromEntity(categoriaProfissionalRepository.save(entity));
    }

    @Transactional
    public CategoriaProfissionalResponse alterarStatusCategoriaProfissional(Long id, boolean ativo) {
        CategoriaProfissional entity = categoriaProfissionalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria profissional nao encontrada."));
        entity.setAtivo(ativo);
        return CategoriaProfissionalResponse.fromEntity(categoriaProfissionalRepository.save(entity));
    }

    @Transactional
    public void excluirCategoriaProfissional(Long id) {
        if (!categoriaProfissionalRepository.existsById(id)) {
            throw new ResourceNotFoundException("Categoria profissional nao encontrada.");
        }
        categoriaProfissionalRepository.deleteById(id);
        categoriaProfissionalRepository.flush();
    }

    // --- Tipos de Avaliacao ---

    @Transactional(readOnly = true)
    public List<TipoAvaliacaoResponse> listarTiposAvaliacao(boolean incluirInativos) {
        List<TipoAvaliacao> lista = incluirInativos
                ? tipoAvaliacaoRepository.findAllByOrderByNomeAsc()
                : tipoAvaliacaoRepository.findAllByAtivoTrueOrderByNomeAsc();
        return lista.stream().map(TipoAvaliacaoResponse::fromEntity).toList();
    }

    @Transactional
    public TipoAvaliacaoResponse criarTipoAvaliacao(TipoAvaliacaoRequest request) {
        String nome = request.nome().trim();
        if (tipoAvaliacaoRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflictException("Ja existe um tipo de avaliacao cadastrado com este nome.");
        }
        validarIntervaloNotas(request.valorMinimo(), request.valorMaximo());

        TipoAvaliacao entity = TipoAvaliacao.builder()
                .nome(nome)
                .descricao(trimOrNull(request.descricao()))
                .escalaTipo(request.escalaTipo() != null ? request.escalaTipo() : EscalaTipo.NUMERICA)
                .valorMinimo(request.valorMinimo())
                .valorMaximo(request.valorMaximo())
                .ativo(request.ativo() != null ? request.ativo() : true)
                .build();
        return TipoAvaliacaoResponse.fromEntity(tipoAvaliacaoRepository.save(entity));
    }

    @Transactional
    public TipoAvaliacaoResponse atualizarTipoAvaliacao(Long id, TipoAvaliacaoRequest request) {
        TipoAvaliacao entity = tipoAvaliacaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de avaliacao nao encontrado."));
        String nome = request.nome().trim();
        if (tipoAvaliacaoRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ConflictException("Ja existe outro tipo de avaliacao cadastrado com este nome.");
        }
        validarIntervaloNotas(request.valorMinimo(), request.valorMaximo());

        entity.setNome(nome);
        entity.setDescricao(trimOrNull(request.descricao()));
        if (request.escalaTipo() != null) {
            entity.setEscalaTipo(request.escalaTipo());
        }
        entity.setValorMinimo(request.valorMinimo());
        entity.setValorMaximo(request.valorMaximo());
        if (request.ativo() != null) {
            entity.setAtivo(request.ativo());
        }
        return TipoAvaliacaoResponse.fromEntity(tipoAvaliacaoRepository.save(entity));
    }

    @Transactional
    public TipoAvaliacaoResponse alterarStatusTipoAvaliacao(Long id, boolean ativo) {
        TipoAvaliacao entity = tipoAvaliacaoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de avaliacao nao encontrado."));
        entity.setAtivo(ativo);
        return TipoAvaliacaoResponse.fromEntity(tipoAvaliacaoRepository.save(entity));
    }

    @Transactional
    public void excluirTipoAvaliacao(Long id) {
        if (!tipoAvaliacaoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Tipo de avaliacao nao encontrado.");
        }
        tipoAvaliacaoRepository.deleteById(id);
        tipoAvaliacaoRepository.flush();
    }

    private void validarIntervaloNotas(Double minimo, Double maximo) {
        if (minimo != null && maximo != null && minimo > maximo) {
            throw new BusinessException("O valor minimo da avaliacao nao pode ser maior que o valor maximo.");
        }
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
