package app.reseam.patches.xodo.pro

import app.reseam.patch.*
import app.reseam.patch.dex.Opcode
import app.reseam.patches.xodo.XodoPatchStrings
import app.reseam.patches.xodo.core.XODO

@Suppress("unused")
val enablePro = patch(XodoPatchStrings.enablePro) {
    description(XodoPatchStrings.enableProDescription)
    compatibleWith(XODO)

    execute {
        method("userProStatus method") {
            strings("syncUserInfo userStatus: ", "syncUserInfo userData: ")
        }.point {
            string("syncUserInfo userData: ")
        }.next {
                opcode(Opcode.INVOKE_DIRECT_RANGE)
        }.let {
            val userInfoConstructorTarget = it.callee("UserInfo constructor")
            it.next {
                string("insert: ")
            }.next {
                opcode(Opcode.INVOKE_DIRECT)
            }.let { it2 ->
                val daoGetterTarget = it2.callee("DAO getter")
                it2.next {
                    invokeInterface {
                        owner(daoGetterTarget.returnType)
                    }
                }.let { it3 ->
                    val daoInsertTarget = it3.callee("DAO insert")
                    it3.next {
                        opcode(Opcode.RETURN_OBJECT)
                    }.before {
                        val userInfo = newInstance(
                            userInfoConstructorTarget.owner,
                            userInfoConstructorTarget.proto,
                            long(1),
                            string("ReSeam"),
                            string("ReSeam"),
                            string("ReSeam"),
                            string("ReSeam"),
                            string("ReSeam"),
                            int(1),
                            string("Monthly"),
                            string("ReSeam"),
                        )

                        val dao = thisObject.call(daoGetterTarget)
                        dao.call(daoInsertTarget, userInfo)
                    }
                }
            }
        }
    }
}