/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.gamblingsearchfrontend.forms

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers

class PostcodeFormProviderSpec extends AnyFreeSpec with Matchers {

  private val form = new PostcodeFormProvider()()

  private val requiredKey = "searchForRegisteredBusiness.error.required"
  private val invalidKey  = "searchForRegisteredBusiness.error.invalid"

  private def errors(value: String): Seq[String] = form.bind(Map("value" -> value)).errors.map(_.message)

  "PostcodeFormProvider" - {

    "must bind a valid postcode, converting it to upper case" in {
      form.bind(Map("value" -> "G5 8NP")).value mustBe Some("G5 8NP")
      form.bind(Map("value" -> "sw1a 1aa")).value mustBe Some("SW1A 1AA")
    }

    "must trim and collapse whitespace before validating" in {
      form.bind(Map("value" -> "  G5   8NP ")).value mustBe Some("G5 8NP")
    }

    "must return the required error when the value is missing, empty or only spaces" in {
      form.bind(Map.empty[String, String]).errors.map(_.message) mustBe Seq(requiredKey)
      errors("") mustBe Seq(requiredKey)
      errors("   ") mustBe Seq(requiredKey)
    }

    "must return the invalid error for a badly formatted postcode" in {
      Seq("G58NP", "12345", "G5 8N", "GGG5 8NP", "G5 8NP!").foreach { invalid =>
        errors(invalid) mustBe Seq(invalidKey)
      }
    }

    "must unbind the value" in {
      form.fill("G5 8NP").data mustBe Map("value" -> "G5 8NP")
    }
  }
}
