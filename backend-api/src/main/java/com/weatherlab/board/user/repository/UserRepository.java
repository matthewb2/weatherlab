package com.weatherlab.board.user.repository;

import com.weatherlab.board.user.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmail(String email);
    Optional<UserEntity> findByName(String name);
    boolean existsByEmail(String email);

    @Query("""
        select u from UserEntity u
        where (:id is null or u.id = :id)
          and (:email is null or lower(u.email) = lower(:email))
          and (:name is null or lower(u.name) like lower(concat('%', :name, '%')))
          and (:phone is null or u.phone = :phone)
          and (:type is null or u.type = :type)
          and (:address is null or lower(u.address) like lower(concat('%', :address, '%')))
        """)
    Page<UserEntity> search(
        @Param("id") Long id,
        @Param("email") String email,
        @Param("name") String name,
        @Param("phone") String phone,
        @Param("type") String type,
        @Param("address") String address,
        Pageable pageable
    );
}