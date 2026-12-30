package com.target.ydbank.config.org.convert;

import com.target.ydbank.config.org.dto.SysDeptAddDTO;
import com.target.ydbank.config.org.dto.SysDeptUpdateDTO;
import com.target.ydbank.config.org.dto.SysDeptVO;
import com.target.ydbank.config.org.entity.SysDept;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-29T16:53:25+0800",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.12 (Microsoft)"
)
@Component
public class SysDeptConvertImpl implements SysDeptConvert {

    @Override
    public SysDept toEntity(SysDeptAddDTO dto) {
        if ( dto == null ) {
            return null;
        }

        SysDept sysDept = new SysDept();

        sysDept.setDeptCode( dto.getDeptCode() );
        sysDept.setDeptName( dto.getDeptName() );
        sysDept.setOrgId( dto.getOrgId() );
        sysDept.setSortNo( dto.getSortNo() );
        sysDept.setRemark( dto.getRemark() );

        return sysDept;
    }

    @Override
    public void updateEntity(SysDeptUpdateDTO dto, SysDept entity) {
        if ( dto == null ) {
            return;
        }

        entity.setVersion( dto.getVersion() );
        entity.setDeptCode( dto.getDeptCode() );
        entity.setDeptName( dto.getDeptName() );
        entity.setOrgId( dto.getOrgId() );
        entity.setSortNo( dto.getSortNo() );
        entity.setRemark( dto.getRemark() );
    }

    @Override
    public SysDeptVO toVO(SysDept entity) {
        if ( entity == null ) {
            return null;
        }

        SysDeptVO sysDeptVO = new SysDeptVO();

        sysDeptVO.setId( entity.getId() );
        sysDeptVO.setDeptCode( entity.getDeptCode() );
        sysDeptVO.setDeptName( entity.getDeptName() );
        sysDeptVO.setOrgId( entity.getOrgId() );
        sysDeptVO.setSortNo( entity.getSortNo() );
        sysDeptVO.setStatus( entity.getStatus() );
        sysDeptVO.setRemark( entity.getRemark() );
        sysDeptVO.setCreateTime( entity.getCreateTime() );
        sysDeptVO.setUpdateTime( entity.getUpdateTime() );

        return sysDeptVO;
    }
}
