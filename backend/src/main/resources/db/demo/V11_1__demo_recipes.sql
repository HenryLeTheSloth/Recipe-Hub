-- Công thức mẫu để máy vừa clone repo có sẵn nội dung. Chỉ chạy khi spring.flyway.locations có classpath:db/demo
-- (mặc định có; production đặt SPRING_FLYWAY_LOCATIONS=classpath:db/migration).
-- Đánh số V11_1 để chạy ngay sau V11: migration sau này sẽ nâng cấp dữ liệu mẫu như dữ liệu thật.

-- Tác giả mẫu: khóa và không có mật khẩu dùng được ('{bcrypt}!' không khớp chuỗi nào) nên không ai đăng nhập được.
insert into users (email, username, password_hash, display_name, email_verified_at, locked)
values ('demo@recipehub.local', 'bep_recipe_hub', '{bcrypt}!', 'Bếp Recipe Hub', now(), true);

insert into user_roles (user_id, role_id)
select u.id, r.id from users u, roles r where u.username = 'bep_recipe_hub' and r.code = 'MEMBER';

insert into recipes (author_id, category_id, title, slug, summary, servings, prep_minutes, cook_minutes, difficulty,
                     status, published_at)
select u.id, c.id, v.title, v.slug, v.summary, v.servings, v.prep, v.cook, v.difficulty, 'PUBLISHED',
       now() - v.age
from (values
    ('Canh chua cá basa', 'canh-chua-ca-basa', 'mon-canh',
     'Canh chua miền Nam chua thanh từ me, ngọt từ dứa và cà chua, thơm rau mùi. Ăn với cơm trắng là đủ bữa.',
     4, 20, 25, 'EASY', interval '1 day'),
    ('Thịt kho trứng', 'thit-kho-trung', 'mon-chinh',
     'Thịt ba chỉ kho mềm với trứng vịt trong nước dừa, nước kho màu cánh gián, để được vài ngày.',
     4, 20, 90, 'MEDIUM', interval '2 days'),
    ('Rau muống xào tỏi', 'rau-muong-xao-toi', 'mon-chinh',
     'Rau xanh giòn, thơm tỏi phi, xong trong mười phút.',
     2, 10, 5, 'EASY', interval '3 days'),
    ('Gà xào sả ớt', 'ga-xao-sa-ot', 'mon-chinh',
     'Thịt gà săn, thấm vị mặn ngọt, cay nhẹ, thơm sả phi vàng.',
     3, 20, 20, 'EASY', interval '4 days'),
    ('Đậu phụ sốt cà chua', 'dau-phu-sot-ca-chua', 'mon-chay',
     'Đậu chiên vàng rồi om trong sốt cà chua sệt. Món chay rẻ, nhanh, trẻ con cũng thích.',
     3, 10, 20, 'EASY', interval '5 days'),
    ('Chè chuối nước cốt dừa', 'che-chuoi-nuoc-cot-dua', 'trang-mieng',
     'Chuối xiêm chín nấu với nước cốt dừa, rắc lạc rang. Ăn nóng hay lạnh đều ngon.',
     4, 15, 25, 'EASY', interval '6 days')
) as v (title, slug, category, summary, servings, prep, cook, difficulty, age)
join categories c on c.slug = v.category
cross join users u
where u.username = 'bep_recipe_hub';

insert into recipe_tags (recipe_id, tag_id)
select r.id, t.id
from (values
    ('canh-chua-ca-basa', 'mon-nam'), ('canh-chua-ca-basa', 'it-calo'),
    ('thit-kho-trung', 'mon-nam'),
    ('rau-muong-xao-toi', 'nhanh-gon'), ('rau-muong-xao-toi', 'it-calo'),
    ('ga-xao-sa-ot', 'mon-trung'),
    ('dau-phu-sot-ca-chua', 'nhanh-gon'), ('dau-phu-sot-ca-chua', 'mon-bac'), ('dau-phu-sot-ca-chua', 'cho-tre-em'),
    ('che-chuoi-nuoc-cot-dua', 'mon-nam'), ('che-chuoi-nuoc-cot-dua', 'cho-tre-em')
) as v (recipe, tag)
join recipes r on r.slug = v.recipe
join tags t on t.slug = v.tag;

insert into recipe_ingredients (recipe_id, ingredient_id, quantity, unit, note, position)
select r.id, i.id, v.quantity, v.unit, v.note, v.position
from (values
    ('canh-chua-ca-basa', 'ca-basa', 500, 'G', 'cắt khúc', 0),
    ('canh-chua-ca-basa', 'ca-chua', 2, 'PIECE', 'bổ múi cau', 1),
    ('canh-chua-ca-basa', 'dua', 150, 'G', 'thái lát', 2),
    ('canh-chua-ca-basa', 'gia-do', 100, 'G', null, 3),
    ('canh-chua-ca-basa', 'giam', 2, 'TBSP', 'hoặc 30 g me chua', 4),
    ('canh-chua-ca-basa', 'nuoc-mam', 2, 'TBSP', null, 5),
    ('canh-chua-ca-basa', 'duong', 1, 'TBSP', null, 6),
    ('canh-chua-ca-basa', 'rau-mui', 20, 'G', null, 7),
    ('thit-kho-trung', 'thit-ba-chi', 600, 'G', 'cắt miếng vuông', 0),
    ('thit-kho-trung', 'trung-vit', 6, 'PIECE', 'luộc, bóc vỏ', 1),
    ('thit-kho-trung', 'nuoc-dua', 500, 'ML', null, 2),
    ('thit-kho-trung', 'nuoc-mam', 3, 'TBSP', null, 3),
    ('thit-kho-trung', 'duong', 2, 'TBSP', 'thắng nước màu', 4),
    ('thit-kho-trung', 'toi', 3, 'PIECE', 'tép, băm', 5),
    ('thit-kho-trung', 'tieu', 1, 'PINCH', null, 6),
    ('rau-muong-xao-toi', 'rau-muong', 500, 'G', 'nhặt khúc, rửa sạch', 0),
    ('rau-muong-xao-toi', 'toi', 5, 'PIECE', 'tép, đập dập', 1),
    ('rau-muong-xao-toi', 'dau-an', 2, 'TBSP', null, 2),
    ('rau-muong-xao-toi', 'hat-nem', 1, 'TSP', null, 3),
    ('ga-xao-sa-ot', 'thit-ga', 500, 'G', 'chặt miếng nhỏ', 0),
    ('ga-xao-sa-ot', 'sa', 4, 'PIECE', 'cây, băm nhỏ', 1),
    ('ga-xao-sa-ot', 'ot', 2, 'PIECE', 'thái lát', 2),
    ('ga-xao-sa-ot', 'toi', 3, 'PIECE', 'tép, băm', 3),
    ('ga-xao-sa-ot', 'nuoc-mam', 2, 'TBSP', null, 4),
    ('ga-xao-sa-ot', 'duong', 1, 'TBSP', null, 5),
    ('ga-xao-sa-ot', 'dau-an', 2, 'TBSP', null, 6),
    ('dau-phu-sot-ca-chua', 'dau-phu', 4, 'PIECE', 'bìa, cắt miếng vừa ăn', 0),
    ('dau-phu-sot-ca-chua', 'ca-chua', 3, 'PIECE', 'thái hạt lựu', 1),
    ('dau-phu-sot-ca-chua', 'hanh-la', 20, 'G', null, 2),
    ('dau-phu-sot-ca-chua', 'nuoc-tuong', 1, 'TBSP', null, 3),
    ('dau-phu-sot-ca-chua', 'duong', 1, 'TSP', null, 4),
    ('dau-phu-sot-ca-chua', 'dau-an', 200, 'ML', 'để chiên', 5),
    ('che-chuoi-nuoc-cot-dua', 'chuoi', 6, 'PIECE', 'chuối xiêm chín', 0),
    ('che-chuoi-nuoc-cot-dua', 'nuoc-dua', 400, 'ML', 'nước cốt dừa', 1),
    ('che-chuoi-nuoc-cot-dua', 'duong', 80, 'G', null, 2),
    ('che-chuoi-nuoc-cot-dua', 'muoi', 1, 'PINCH', null, 3),
    ('che-chuoi-nuoc-cot-dua', 'lac', 30, 'G', 'rang, giã dập', 4)
) as v (recipe, ingredient, quantity, unit, note, position)
join recipes r on r.slug = v.recipe
join ingredients i on i.slug = v.ingredient;

insert into recipe_steps (recipe_id, step_no, content)
select r.id, v.step_no, v.content
from (values
    ('canh-chua-ca-basa', 1, 'Cá rửa với nước muối loãng cho hết nhớt, ướp với 1 thìa nước mắm trong 10 phút.'),
    ('canh-chua-ca-basa', 2, 'Đun sôi 1,2 lít nước, cho giấm (hoặc nước me), dứa và đường vào, nêm vị chua ngọt theo khẩu vị.'),
    ('canh-chua-ca-basa', 3, 'Thả cá vào nấu lửa vừa khoảng 7 phút, hớt bọt cho nước trong.'),
    ('canh-chua-ca-basa', 4, 'Cho cà chua và giá đỗ, nêm nước mắm còn lại, sôi lại thì tắt bếp, rắc rau mùi.'),
    ('thit-kho-trung', 1, 'Ướp thịt với nước mắm, tỏi băm và tiêu trong 30 phút.'),
    ('thit-kho-trung', 2, 'Thắng đường trong nồi đến màu cánh gián, cho thịt vào đảo đến khi săn lại.'),
    ('thit-kho-trung', 3, 'Đổ nước dừa ngập thịt, đun sôi rồi hạ nhỏ lửa, hớt bọt, kho khoảng 60 phút.'),
    ('thit-kho-trung', 4, 'Cho trứng vào kho thêm 20 phút đến khi trứng ngấm màu, nêm lại cho vừa.'),
    ('rau-muong-xao-toi', 1, 'Chần rau muống qua nước sôi có chút muối khoảng 30 giây, vớt ra ngâm nước lạnh cho giữ màu xanh.'),
    ('rau-muong-xao-toi', 2, 'Phi thơm tỏi với dầu ăn ở lửa lớn.'),
    ('rau-muong-xao-toi', 3, 'Cho rau vào đảo nhanh tay 1–2 phút, nêm hạt nêm rồi tắt bếp ngay.'),
    ('ga-xao-sa-ot', 1, 'Ướp gà với nước mắm, đường, một nửa sả và tỏi băm trong 15 phút.'),
    ('ga-xao-sa-ot', 2, 'Phi phần sả, tỏi còn lại với dầu cho vàng thơm, vớt bớt ra để rắc lên sau.'),
    ('ga-xao-sa-ot', 3, 'Cho gà vào xào lửa lớn đến khi săn, thêm 50 ml nước, đậy nắp om 10 phút.'),
    ('ga-xao-sa-ot', 4, 'Mở nắp, cho ớt, đảo đến khi nước sánh lại; bày ra đĩa, rắc sả phi lên trên.'),
    ('dau-phu-sot-ca-chua', 1, 'Thấm khô đậu, chiên vàng các mặt rồi vớt ra để ráo dầu.'),
    ('dau-phu-sot-ca-chua', 2, 'Để lại 1 thìa dầu trong chảo, xào cà chua với chút muối đến khi nhuyễn.'),
    ('dau-phu-sot-ca-chua', 3, 'Thêm nước tương, đường và 100 ml nước, đun đến khi sốt sệt.'),
    ('dau-phu-sot-ca-chua', 4, 'Cho đậu vào om 5 phút cho ngấm sốt, rắc hành lá rồi tắt bếp.'),
    ('che-chuoi-nuoc-cot-dua', 1, 'Chuối bóc vỏ, cắt khúc, ướp với một nửa lượng đường trong 15 phút.'),
    ('che-chuoi-nuoc-cot-dua', 2, 'Đun 500 ml nước với phần đường còn lại và muối, cho chuối vào nấu 10 phút.'),
    ('che-chuoi-nuoc-cot-dua', 3, 'Đổ nước cốt dừa vào, khuấy nhẹ, đun lửa nhỏ thêm 5 phút rồi tắt bếp.'),
    ('che-chuoi-nuoc-cot-dua', 4, 'Múc ra chén, rắc lạc rang lên trên.')
) as v (recipe, step_no, content)
join recipes r on r.slug = v.recipe;
