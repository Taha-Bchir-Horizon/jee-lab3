package edu.campus.library.service;

import edu.campus.library.domain.Member;
import edu.campus.library.domain.NewMember;
import edu.campus.library.interceptor.Logged;
import edu.campus.library.persistence.MemberEntity;
import edu.campus.library.repository.MemberRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
@Logged
public class MemberService {

    private MemberRepository repository;

    protected MemberService() {
    }

    @Inject
    public MemberService(MemberRepository repository) {
        this.repository = repository;
    }

    public List<Member> findAll() {
        return repository.findAll().stream()
                .map(MemberEntity::toDto)
                .toList();
    }

    public Optional<Member> find(long id) {
        return repository.find(id).map(MemberEntity::toDto);
    }

    @Transactional
    public Member create(NewMember request) {
        MemberEntity saved = repository.save(new MemberEntity(request.name(), request.email()));
        return saved.toDto();
    }
}
