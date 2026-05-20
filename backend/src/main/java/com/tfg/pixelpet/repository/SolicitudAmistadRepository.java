package com.tfg.pixelpet.repository;

import com.tfg.pixelpet.model.EstadoSolicitudAmistad;
import com.tfg.pixelpet.model.SolicitudAmistad;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudAmistadRepository extends JpaRepository<SolicitudAmistad, UUID> {

    @Query("""
        select friendship
        from SolicitudAmistad friendship
        where (friendship.requester.id = :userId and friendship.addressee.id = :otherUserId)
           or (friendship.requester.id = :otherUserId and friendship.addressee.id = :userId)
        """)
    Optional<SolicitudAmistad> findBetweenUsers(
        @Param("userId") UUID userId,
        @Param("otherUserId") UUID otherUserId
    );

    @Query("""
        select friendship
        from SolicitudAmistad friendship
        where friendship.status = :status
          and (friendship.requester.id = :userId or friendship.addressee.id = :userId)
        order by friendship.createdAt desc
        """)
    List<SolicitudAmistad> findByUserIdAndStatus(
        @Param("userId") UUID userId,
        @Param("status") EstadoSolicitudAmistad status
    );

    List<SolicitudAmistad> findByAddresseeIdAndStatusOrderByCreatedAtDesc(
        UUID addresseeId,
        EstadoSolicitudAmistad status
    );

    List<SolicitudAmistad> findByRequesterIdAndStatusOrderByCreatedAtDesc(
        UUID requesterId,
        EstadoSolicitudAmistad status
    );

    @Query("""
        select count(friendship) > 0
        from SolicitudAmistad friendship
        where friendship.status = com.tfg.pixelpet.model.EstadoSolicitudAmistad.ACCEPTED
          and ((friendship.requester.id = :userId and friendship.addressee.id = :otherUserId)
            or (friendship.requester.id = :otherUserId and friendship.addressee.id = :userId))
        """)
    boolean existsAcceptedBetweenUsers(
        @Param("userId") UUID userId,
        @Param("otherUserId") UUID otherUserId
    );
}
