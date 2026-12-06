package com.assessment.library.mapper;

import com.assessment.library.dto.MemberResponse;
import com.assessment.library.entity.Members;
import org.springframework.stereotype.Component;

@Component
public class MemberMapper {

    public MemberResponse toResponse(Members borrower) {
        return new MemberResponse(
                borrower.getId(),
                borrower.getName(),
                borrower.getEmail(),
                borrower.getActive()
        );
    }
}
