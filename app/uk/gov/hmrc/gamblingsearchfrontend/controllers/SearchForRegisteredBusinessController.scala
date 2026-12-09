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

package uk.gov.hmrc.gamblingsearchfrontend.controllers

import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.gamblingsearchfrontend.forms.PostcodeFormProvider
import uk.gov.hmrc.gamblingsearchfrontend.models.{PaginationParams, RegisteredBusiness}
import uk.gov.hmrc.gamblingsearchfrontend.services.GamblingService
import uk.gov.hmrc.gamblingsearchfrontend.views.html.SearchForRegisteredBusinessView
import uk.gov.hmrc.http.UpstreamErrorResponse
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class SearchForRegisteredBusinessController @Inject() (
                                                        override val messagesApi: MessagesApi,
                                                        val controllerComponents: MessagesControllerComponents,
                                                        formProvider: PostcodeFormProvider,
                                                        view: SearchForRegisteredBusinessView,
                                                        gamblingService: GamblingService
                                                      )(using ExecutionContext)
  extends FrontendBaseController
    with I18nSupport {

  private val form     = formProvider()
  private val pageSize = 10

  def onPageLoad: Action[AnyContent] = Action.async { implicit request =>
    request.getQueryString("postcode") match {
      case None => Future.successful(Ok(view(form)))
      case Some(postcode) =>
        form
          .bind(Map("value" -> postcode))
          .fold(
            formWithErrors => Future.successful(BadRequest(view(formWithErrors))),

            validPostcode => {
              val requestedPage =
                request.getQueryString("page")
                  .flatMap(_.toIntOption)
                  .getOrElse(1)
                  .max(1)
                  .min(100)

              gamblingService
                .getMGDBusinessSearch(
                  "mgd",
                  validPostcode.toUpperCase,
                  pageSize,
                  requestedPage
                )
                .map { response =>
                  val results = response.items.map { item =>
                    val name = (item.businessName, item.tradingName) match {
                      case (Some(businessName), Some(tradingName)) =>
                        s"$businessName (trading as $tradingName)"
                      case (Some(businessName), None) =>
                        businessName
                      case (None, Some(tradingName)) =>
                        tradingName
                      case _ =>
                        ""
                    }

                    RegisteredBusiness(name, item.address.getOrElse(""))
                  }

                  results match {
                    case Nil => Redirect(routes.PageNotFoundController.onPageLoad)

                    case _ =>
                      val pagination = PaginationParams(response.totalRows.toInt, pageSize, requestedPage)

                      Ok(view(form.fill(validPostcode), results, pagination))
                  }
                }
                .recover {
                  case e: UpstreamErrorResponse if e.statusCode == NOT_FOUND =>
                    Redirect(routes.PageNotFoundController.onPageLoad)
                }
            }
          )
    }
  }

  def onSubmit: Action[AnyContent] = Action { implicit request =>
    form
      .bindFromRequest()
      .fold(
        formWithErrors => BadRequest(view(formWithErrors)),
        postcode =>
          Redirect(
            routes.SearchForRegisteredBusinessController.onPageLoad.url,
            Map("postcode" -> Seq(postcode))
          )
      )
  }
}
