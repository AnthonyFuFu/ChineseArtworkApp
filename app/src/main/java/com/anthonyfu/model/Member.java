package com.anthonyfu.model;

import java.util.Objects;

/** 個人資料。 */
public class Member {
    public String displayName = "李小明";
    public String fullName = "李小明";
    public String email = "xiaoming.li@example.com";
    /** 256×256 JPEG 的 Base64；沒有則顯示名字首字。 */
    public String avatar;

    public Member copy() {
        Member member = new Member();
        member.displayName = displayName;
        member.fullName = fullName;
        member.email = email;
        member.avatar = avatar;
        return member;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Member
                && displayName.equals(((Member) other).displayName)
                && fullName.equals(((Member) other).fullName)
                && email.equals(((Member) other).email)
                && Objects.equals(avatar, ((Member) other).avatar);
    }

    @Override
    public int hashCode() {
        return Objects.hash(displayName, fullName, email, avatar);
    }
}
