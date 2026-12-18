package edu.campus.library.repository;

import edu.campus.library.persistence.MemberEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class JpaMemberRepository implements MemberRepository {

    @PersistenceContext(unitName = "libraryPU")
    private EntityManager em;

    @Override
    public List<MemberEntity> findAll() {
        return em.createQuery("SELECT m FROM MemberEntity m ORDER BY m.id", MemberEntity.class)
                .getResultList();
    }

    @Override
    public Optional<MemberEntity> find(long id) {
        return Optional.ofNullable(em.find(MemberEntity.class, id));
    }

    @Override
    public MemberEntity save(MemberEntity member) {
        if (member.getId() == null) {
            em.persist(member);
            em.flush();
            return member;
        }
        return em.merge(member);
    }
}
