package cn.byp.trigger.http;

import cn.byp.api.IUserService;
import cn.byp.api.dto.LoginRequestDTO;
import cn.byp.api.dto.LoginResponseDTO;
import cn.byp.api.dto.RegisterRequestDTO;
import cn.byp.api.dto.RegisterResponseDTO;
import cn.byp.api.response.Response;
import cn.byp.domain.marketing.service.IMarketingDomainService;
import cn.byp.infrastructure.dao.ICrowdTagsDetailDao;
import cn.byp.infrastructure.dao.IUserDao;
import cn.byp.infrastructure.dao.po.CrowdTagsDetail;
import cn.byp.infrastructure.dao.po.User;
import cn.byp.infrastructure.redis.IRedisService;
import cn.byp.types.enums.ResponseCode;
import cn.byp.trigger.service.AuthSessionService;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RBitSet;
import org.springframework.web.bind.annotation.*;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * @description 用户服务Controller
 */
@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/gbm/user/")
public class UserController implements IUserService {

    /** 默认人群标签ID */
    private static final String DEFAULT_TAG_ID = "RQ_KJHKL98UU78H66554GFDV";

    @Resource
    private IUserDao userDao;

    @Resource
    private ICrowdTagsDetailDao crowdTagsDetailDao;

    @Resource
    private IRedisService redisService;

    @Resource
    private IMarketingDomainService marketingDomainService;

    @Resource
    private AuthSessionService authSessionService;

    @RequestMapping(value = "login", method = RequestMethod.POST)
    @Override
    public Response<LoginResponseDTO> login(@RequestBody LoginRequestDTO requestDTO) {
        try {
            log.info("用户登录请求:{}", requestDTO.getUserId());

            // 参数校验
            if (StringUtils.isBlank(requestDTO.getUserId()) || StringUtils.isBlank(requestDTO.getPassword())) {
                return Response.<LoginResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("用户名或密码不能为空")
                        .build();
            }

            // MD5加密密码
            String encryptedPassword = md5(requestDTO.getPassword());

            // 查询用户
            User user = userDao.queryUserByUserIdAndPassword(requestDTO.getUserId(), encryptedPassword);

            if (user == null) {
                log.warn("用户登录失败，用户名或密码错误:{}", requestDTO.getUserId());
                return Response.<LoginResponseDTO>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("用户名或密码错误")
                        .build();
            }

            log.info("用户登录成功:{}", requestDTO.getUserId());

            try {
                marketingDomainService.grantLoginPoints(requestDTO.getUserId());
            } catch (Exception e) {
                log.warn("登录赠送积分失败 userId:{}", requestDTO.getUserId(), e);
            }

            return Response.<LoginResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(LoginResponseDTO.builder()
                            .userId(user.getUserId())
                            .nickname(user.getNickname())
                            .role(user.getRole() != null ? user.getRole() : "USER")
                            .sessionToken(authSessionService.create(user.getUserId()))
                            .build())
                    .build();

        } catch (Exception e) {
            log.error("用户登录异常:{}", requestDTO.getUserId(), e);
            return Response.<LoginResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    @RequestMapping(value = "register", method = RequestMethod.POST)
    @Override
    public Response<RegisterResponseDTO> register(@RequestBody RegisterRequestDTO requestDTO) {
        try {
            log.info("用户注册请求:{}", requestDTO.getUserId());

            // 参数校验
            if (StringUtils.isBlank(requestDTO.getUserId()) || StringUtils.isBlank(requestDTO.getPassword())) {
                return Response.<RegisterResponseDTO>builder()
                        .code(ResponseCode.ILLEGAL_PARAMETER.getCode())
                        .info("用户名或密码不能为空")
                        .build();
            }

            // 检查用户是否已存在
            User existUser = userDao.queryUserByUserId(requestDTO.getUserId());
            if (existUser != null) {
                log.warn("用户注册失败，用户名已存在:{}", requestDTO.getUserId());
                return Response.<RegisterResponseDTO>builder()
                        .code(ResponseCode.UN_ERROR.getCode())
                        .info("用户名已存在")
                        .build();
            }

            // MD5加密密码
            String encryptedPassword = md5(requestDTO.getPassword());

            // 创建用户
            User user = User.builder()
                    .userId(requestDTO.getUserId())
                    .password(encryptedPassword)
                    .nickname(StringUtils.isBlank(requestDTO.getNickname()) ? requestDTO.getUserId() : requestDTO.getNickname())
                    .status(1)
                    .build();

            userDao.insertUser(user);

            // 将用户添加到默认人群标签
            CrowdTagsDetail crowdTagsDetail = CrowdTagsDetail.builder()
                    .tagId(DEFAULT_TAG_ID)
                    .userId(requestDTO.getUserId())
                    .build();

            try {
                crowdTagsDetailDao.addCrowdTagsUserId(crowdTagsDetail);
                log.info("用户已添加到人群标签:{} -> {}", requestDTO.getUserId(), DEFAULT_TAG_ID);

                // 同时更新Redis BitSet
                RBitSet bitSet = redisService.getBitSet(DEFAULT_TAG_ID);
                int index = redisService.getIndexFromUserId(requestDTO.getUserId());
                bitSet.set(index, true);
                log.info("用户已添加到Redis BitSet:{} -> index:{}", requestDTO.getUserId(), index);
            } catch (Exception e) {
                log.error("用户添加到人群标签失败:{}, 错误:{}", requestDTO.getUserId(), e.getMessage(), e);
            }

            log.info("用户注册成功:{}", requestDTO.getUserId());

            try {
                marketingDomainService.grantLoginPoints(requestDTO.getUserId());
            } catch (Exception e) {
                log.warn("注册赠送积分失败 userId:{}", requestDTO.getUserId(), e);
            }

            return Response.<RegisterResponseDTO>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(RegisterResponseDTO.builder()
                            .userId(user.getUserId())
                            .nickname(user.getNickname())
                            .sessionToken(authSessionService.create(user.getUserId()))
                            .build())
                    .build();

        } catch (Exception e) {
            log.error("用户注册异常:{}", requestDTO.getUserId(), e);
            return Response.<RegisterResponseDTO>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(ResponseCode.UN_ERROR.getInfo())
                    .build();
        }
    }

    /**
     * MD5加密
     */
    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : messageDigest) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5加密失败", e);
        }
    }

    /**
     * 同步用户到Redis BitSet（用于已注册但未同步到Redis的用户）
     */
    @RequestMapping(value = "sync_to_redis", method = RequestMethod.GET)
    public Response<String> syncUserToRedis(@RequestParam("userId") String userId) {
        try {
            log.info("同步用户到Redis:{}", userId);

            // 更新Redis BitSet
            RBitSet bitSet = redisService.getBitSet(DEFAULT_TAG_ID);
            int index = redisService.getIndexFromUserId(userId);
            bitSet.set(index, true);

            log.info("用户已同步到Redis BitSet:{} -> index:{}", userId, index);

            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data("用户 " + userId + " 已同步到Redis，index: " + index)
                    .build();

        } catch (Exception e) {
            log.error("同步用户到Redis失败:{}", userId, e);
            return Response.<String>builder()
                    .code(ResponseCode.UN_ERROR.getCode())
                    .info(e.getMessage())
                    .build();
        }
    }

}
