package com.espfor.demo.repository;

import com.espfor.demo.model.Usuario;
import com.espfor.demo.model.enums.PerfilUsuario;
import com.espfor.demo.model.enums.StatusUsuario;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    Optional<Usuario> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    Optional<Usuario> findWithDetalhesById(Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);

    boolean existsByPerfil(PerfilUsuario perfil);

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    List<Usuario> findAllByOrderByNomeAsc();

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    List<Usuario> findByPerfilOrderByNomeAsc(PerfilUsuario perfil);

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    List<Usuario> findByStatusOrderByNomeAsc(StatusUsuario status);

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    List<Usuario> findByPerfilAndStatusOrderByNomeAsc(PerfilUsuario perfil, StatusUsuario status);

    @EntityGraph(attributePaths = {"unidadeSaude", "categoriaProfissional"})
    List<Usuario> findByStatusAndPerfilInOrderByCriadoEmAsc(StatusUsuario status, Collection<PerfilUsuario> perfis);

    long countByPerfilAndStatus(PerfilUsuario perfil, StatusUsuario status);

    List<Usuario> findByPerfilAndStatus(PerfilUsuario perfil, StatusUsuario status);
}
