package com.masu.campusdonation.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.masu.campusdonation.security.CustomUserDetailsService;
import com.masu.campusdonation.security.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(customUserDetailsService).passwordEncoder(passwordEncoder());
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        // 配置安全策略
        http
            // 启用CORS
            .cors().and()
            // 允许所有请求访问，暂时关闭CSRF保护（生产环境建议开启）
            .csrf().disable()
            .authorizeRequests()
            // 公开接口，无需认证
            .antMatchers("/api/v1/auth/**", "/", "/index.html", "/static/**").permitAll()
            // 上传文件访问无需认证
            .antMatchers("/uploads/**").permitAll()
            // 证件上传开放（注册前需用）
            .antMatchers(HttpMethod.POST, "/api/v1/upload/certificate").permitAll()
            // 物品相关的GET请求（查询）无需认证
            .antMatchers(HttpMethod.GET, "/api/v1/items/**").permitAll()
            // 物品相关的POST、PUT、DELETE请求需要认证
            .antMatchers(HttpMethod.POST, "/api/v1/items/**").authenticated()
            .antMatchers(HttpMethod.PUT, "/api/v1/items/**").authenticated()
            .antMatchers(HttpMethod.DELETE, "/api/v1/items/**").authenticated()
            // 评论查询无需认证，发表评论需要认证
            .antMatchers(HttpMethod.GET, "/api/v1/items/*/comments").permitAll()
            .antMatchers(HttpMethod.POST, "/api/v1/items/*/comments").authenticated()
            // 评论更新、删除需要认证
            .antMatchers(HttpMethod.PUT, "/api/v1/comments/**").authenticated()
            .antMatchers(HttpMethod.DELETE, "/api/v1/comments/**").authenticated()
            // 评论点赞相关操作需要认证
            .antMatchers(HttpMethod.POST, "/api/v1/comments/*/like").authenticated()
            .antMatchers(HttpMethod.DELETE, "/api/v1/comments/*/like").authenticated()
            // 私信接口需要认证
            .antMatchers("/api/v1/messages/**").authenticated()
            // 管理员接口需要ADMIN角色
            .antMatchers("/api/admin/**").hasRole("ADMIN")
            // 其他接口需要认证
            .anyRequest().authenticated()
            .and()
            .formLogin().disable()
            .httpBasic().disable()
            // 设置session策略为无状态，不使用session存储认证信息
            .sessionManagement()
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            .and()
            // 添加JWT认证过滤器
            .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
    }
}
