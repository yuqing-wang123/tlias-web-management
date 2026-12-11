package com.itheima.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.mapper.EmpMapper;
import com.itheima.pojo.*;
import com.itheima.service.DeptService;
import com.itheima.service.EmpExprService;
import com.itheima.service.EmpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EmpServiceImpl extends ServiceImpl<EmpMapper, Emp> implements EmpService {

    @Autowired
    private DeptService deptService;

    @Autowired
    private EmpExprService empExprService;

    /**
     *
     * @param param
     * @return返回分页数据
     */
    @Override
    public PageResult<Emp> getPageResult(EmpQueryParam param) {

        Page<Emp> page = new Page<>(param.getPage(), param.getPageSize());

        //根据最近修改时间降序排序
        page.addOrder(OrderItem.desc("update_time"));

//        LambdaQueryWrapper<Emp> queryWrapper = new LambdaQueryWrapper<>();
//        queryWrapper.like(param.getName() != null && param.getName().length() > 0, Emp::getName, param.getName())
//                .ge(param.getGender() != null, Emp::getGender, param.getGender())
//                .between(param.getBegin() != null && param.getEnd() != null, Emp::getEntryDate, param.getBegin(), param.getEnd());
//
//        page = page(page,queryWrapper);

        page =lambdaQuery().like(param.getName() != null && param.getName().length() > 0, Emp::getName, param.getName())
                .ge(param.getGender() != null, Emp::getGender, param.getGender())
                .between(param.getBegin() != null && param.getEnd() != null, Emp::getEntryDate, param.getBegin(), param.getEnd())
                .page(page);



        List<Emp> emps = page.getRecords();

        List<Integer> deptIds = emps.stream().map(emp -> emp.getDeptId()).collect(Collectors.toList());

        if(deptIds != null && !deptIds.isEmpty()){

            List<Dept> depts = deptService.listByIds(deptIds);

            emps.forEach(emp -> {
                depts.forEach(dept -> {
                    if(emp.getDeptId() != null && emp.getDeptId().equals(dept.getId())){
                        emp.setDeptName(dept.getName());
                    }
                });
            });
        }

        return new PageResult<>(page.getTotal(), emps);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveEmp(Emp emp) {

        //手动添加时间信息
        emp.setCreateTime(LocalDateTime.now());
        emp.setUpdateTime(LocalDateTime.now());
        //保存员工基本信息
        save(emp);
        //获取员工经历信息
        List<EmpExpr> exprList = emp.getExprList();
        //将员工id保存到员工经历信息中
        if(exprList != null && !exprList.isEmpty()){
            exprList.forEach(expr -> {
                expr.setEmpId(emp.getId());
            });
            //保存员工经历信息
            empExprService.saveBatch(exprList);
        }


    }

    @Override
    public Emp getEmpById(Integer id) {

        //根据id查询员工信息
        Emp emp = getById(id);
        //根据员工id查询员工经历信息
        List<EmpExpr> exprList = empExprService.list(new LambdaQueryWrapper<EmpExpr>().eq(EmpExpr::getEmpId, id));
        emp.setExprList(exprList);

        return emp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateEmp(Emp emp) {

        //修改员工基本信息
        emp.setUpdateTime(LocalDateTime.now());
        updateById(emp);

        //删除员工工作经历信息
        empExprService.remove(new LambdaQueryWrapper<EmpExpr>().eq(EmpExpr::getEmpId, emp.getId()));

        //保存员工工作经历信息
        List<EmpExpr> exprList = emp.getExprList();
        //将员工id保存到员工经历信息中
        if(exprList != null && !exprList.isEmpty()){
            exprList.forEach(expr -> {
                expr.setEmpId(emp.getId());
            });
            //保存员工经历信息
            empExprService.saveBatch(exprList);
        }

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByIds(List<Integer> ids) {

        //批量删除员工信息
        removeByIds(ids);

        //批量删除员工经历信息
        empExprService.remove(new LambdaQueryWrapper<EmpExpr>().in(EmpExpr::getEmpId, ids));
    }
}
