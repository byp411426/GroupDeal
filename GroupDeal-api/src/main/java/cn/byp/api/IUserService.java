package cn.byp.api;

import cn.byp.api.dto.LoginRequestDTO;
import cn.byp.api.dto.LoginResponseDTO;
import cn.byp.api.dto.RegisterRequestDTO;
import cn.byp.api.dto.RegisterResponseDTO;
import cn.byp.api.response.Response;

/**
 * @description 用户服务接口
 */
public interface IUserService {

    /**
     * 用户登录
     *
     * @param requestDTO 登录请求
     * @return 登录结果
     */
    Response<LoginResponseDTO> login(LoginRequestDTO requestDTO);

    /**
     * 用户注册
     *
     * @param requestDTO 注册请求
     * @return 注册结果
     */
    Response<RegisterResponseDTO> register(RegisterRequestDTO requestDTO);

}
