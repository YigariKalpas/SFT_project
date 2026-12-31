package com.didian.user;

import com.didian.common.AuditService;
import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {
    private final AddressMapper addresses;
    private final UserMapper users;
    private final AuditService audit;

    public AddressService(AddressMapper addresses, UserMapper users, AuditService audit) {
        this.addresses = addresses;
        this.users = users;
        this.audit = audit;
    }

    public List<Address> listByUser(long userId) {
        return addresses.listByUser(userId);
    }

    @Transactional
    public Long add(long userId, AddressDTO input) {
        lockAddressBook(userId);
        Address address = fromInput(userId, input);
        if (address.isDefault) addresses.clearDefault(userId);
        if (addresses.insert(address) != 1 || address.id == null) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "地址保存失败");
        }
        return address.id;
    }

    @Transactional
    public boolean update(long userId, long id, AddressDTO input) {
        lockAddressBook(userId);
        // 先确认目标归属，避免失败请求清掉本人的默认地址。
        if (lockOwned(userId, id) == null) return false;
        Address address = fromInput(userId, input);
        address.id = id;
        if (address.isDefault) addresses.clearDefault(userId);
        int rows = addresses.update(address);
        if (address.isDefault && rows != 1) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "默认地址保存失败");
        }
        return rows > 0;
    }

    @Transactional
    public boolean delete(long userId, long id) {
        lockAddressBook(userId);
        Address target = lockOwned(userId, id);
        if (target == null) return false;
        if (target.isDefault) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "删除默认地址前请先指定新的默认地址");
        }
        return addresses.delete(id, userId) > 0;
    }

    // 所有地址写入先锁同一用户，再锁地址，避免两个请求各持一行后相互等待。
    private void lockAddressBook(long userId) {
        if (users.lockAddressOwner(userId) == null) {
            throw new BizException(ErrorCode.BAD_PARAM, "用户不存在");
        }
    }

    private Address lockOwned(long userId, long id) {
        Address target = addresses.lockById(id);
        if (target != null && target.userId != userId) {
            audit.denied("ADDRESS", id, userId, "NOT_OWNER");
            throw new BizException(ErrorCode.NO_PERMISSION, "无权操作该地址");
        }
        return target;
    }

    private static Address fromInput(long userId, AddressDTO input) {
        Address address = new Address();
        address.userId = userId;
        address.building = input.building;
        address.room = input.room;
        address.isDefault = input.isDefault;
        address.note = input.note;
        return address;
    }
}
