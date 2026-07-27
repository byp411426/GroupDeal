package cn.byp.infrastructure.dao;

import cn.byp.infrastructure.dao.po.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @description 用户DAO
 */
@Mapper
public interface IUserDao {

    /**
     * 根据用户ID查询用户
     */
    User queryUserByUserId(@Param("userId") String userId);

    /**
     * 插入用户
     */
    void insertUser(User user);

    /**
     * 根据用户ID和密码查询用户（登录验证）
     */
    User queryUserByUserIdAndPassword(@Param("userId") String userId, @Param("password") String password);

}
