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

package uk.gov.hmrc.gamblingsearchfrontend.views

import org.jsoup.Jsoup
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.Request
import play.api.test.FakeRequest
import play.twirl.api.Html
import uk.gov.hmrc.gamblingsearchfrontend.views.html.{ErrorTemplate, Layout}

class LayoutSpec extends AnyFreeSpec with Matchers with GuiceOneAppPerSuite {

  implicit val request: Request[?] = FakeRequest()
  implicit val messages: Messages  = app.injector.instanceOf[MessagesApi].preferred(request)

  "Layout" - {
    val layout  = app.injector.instanceOf[Layout]
    val content = Html("""<p id="content">content</p>""")

    "must wrap content in the two-thirds column by default" in {
      val doc = Jsoup.parse(layout(Some("Title"))(content).body)

      doc.title mustBe "Title"
      doc.select(".govuk-header, .govuk-service-navigation").text must include("The Machine Games Duty register")
      doc.select(".govuk-grid-column-two-thirds #content").size mustBe 1
    }

    "must not wrap content when fullWidth is true" in {
      val doc = Jsoup.parse(layout(Some("Title"), fullWidth = true)(content).body)

      doc.select(".govuk-grid-column-two-thirds #content").size mustBe 0
    }
  }

  "ErrorTemplate" - {
    val template = app.injector.instanceOf[ErrorTemplate]

    "must render the title, heading and message" in {
      val doc = Jsoup.parse(template("Title", "Heading", "Message").body)

      doc.title mustBe "Title"
      doc.select("h1").text mustBe "Heading"
      doc.select("p.govuk-body").text mustBe "Message"
    }
  }
}
