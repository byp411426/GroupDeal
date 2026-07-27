-- Demo coupons for checkout selection testing (user xfg01)
INSERT INTO mk_user_coupon (coupon_id, user_id, template_id, status, grant_source, grant_biz_id, valid_start_time, valid_end_time)
SELECT CONCAT('SEED', template_code, '_xfg01'), 'xfg01', id, 'AVAILABLE', 'SEED', CONCAT('SEED:xfg01:', template_code), NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY)
FROM mk_coupon_template
WHERE template_code IN ('CPN_DIRECT_MINUS_5', 'CPN_95_OFF', 'CPN_FULL_100_MINUS_10')
  AND NOT EXISTS (
      SELECT 1 FROM mk_user_coupon uc
      WHERE uc.grant_biz_id = CONCAT('SEED:xfg01:', mk_coupon_template.template_code)
  );
