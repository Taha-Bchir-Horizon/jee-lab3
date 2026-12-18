package edu.campus.library.repository;

import edu.campus.library.persistence.MemberEntity;

import java.util.List;
import java.util.Optional;

public interface MemberRepository {
    List<MemberEntity> findAll();

    Optional<MemberEntity> find(long id);

    MemberEntity save(MemberEntity member);
}
